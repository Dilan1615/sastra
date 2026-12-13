package com.sastra.api.auth;

import com.sastra.api.config.AppProperties;
import com.sastra.api.error.ApiException;
import com.sastra.api.security.JwtService;
import java.time.Instant;
import java.util.Optional;
import java.util.regex.Pattern;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private static final Pattern MAYUSCULA = Pattern.compile("[A-Z]");
    private static final Pattern MINUSCULA = Pattern.compile("[a-z]");
    private static final Pattern DIGITO = Pattern.compile("[0-9]");

    private final DesarrolladorRepository desarrolladorRepository;
    private final RefreshTokenRepository refreshTokenRepository;
    private final PasswordEncoder passwordEncoder;
    private final JwtService jwtService;
    private final AppProperties properties;

    public AuthService(DesarrolladorRepository desarrolladorRepository,
                       RefreshTokenRepository refreshTokenRepository,
                       PasswordEncoder passwordEncoder,
                       JwtService jwtService,
                       AppProperties properties) {
        this.desarrolladorRepository = desarrolladorRepository;
        this.refreshTokenRepository = refreshTokenRepository;
        this.passwordEncoder = passwordEncoder;
        this.jwtService = jwtService;
        this.properties = properties;
    }

    public record Sesion(String accessToken, String refreshToken, long expiresIn, Desarrollador usuario) {
    }

    @Transactional
    public Desarrollador registrar(RegistroRequest request) {
        validarPassword(request.password());
        String correo = request.correo().trim().toLowerCase();
        if (desarrolladorRepository.existsByCorreoIgnoreCase(correo)) {
            throw ApiException.conflict("Ya existe una cuenta con ese correo");
        }
        Desarrollador desarrollador = new Desarrollador(
                request.nombre().trim(), correo, passwordEncoder.encode(request.password()));
        return desarrolladorRepository.save(desarrollador);
    }

    @Transactional
    public Sesion login(LoginRequest request) {
        Optional<Desarrollador> encontrado = desarrolladorRepository
                .findByCorreoIgnoreCase(request.correo().trim());
        if (encontrado.isEmpty()
                || !passwordEncoder.matches(request.password(), encontrado.get().getPasswordHash())) {
            throw ApiException.unauthorized("Correo o contraseña incorrectos");
        }
        Desarrollador desarrollador = encontrado.get();
        if (!desarrollador.isActivo()) {
            throw ApiException.unauthorized("La cuenta está desactivada");
        }
        return emitirSesion(desarrollador);
    }

    @Transactional
    public Sesion renovar(String refreshToken) {
        RefreshToken almacenado = buscarVigente(refreshToken);
        almacenado.revocar();
        refreshTokenRepository.save(almacenado);
        return emitirSesion(almacenado.getDesarrollador());
    }

    @Transactional
    public void cerrarSesion(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            return;
        }
        refreshTokenRepository.findByTokenHash(Tokens.sha256(refreshToken))
                .ifPresent(token -> {
                    token.revocar();
                    refreshTokenRepository.save(token);
                });
    }

    private RefreshToken buscarVigente(String refreshToken) {
        if (refreshToken == null || refreshToken.isBlank()) {
            throw ApiException.unauthorized("No hay una sesión para renovar");
        }
        RefreshToken almacenado = refreshTokenRepository.findByTokenHash(Tokens.sha256(refreshToken))
                .orElseThrow(() -> ApiException.unauthorized("Token de renovación inválido"));
        if (almacenado.isRevocado() || almacenado.getExpiraEn().isBefore(Instant.now())) {
            throw ApiException.unauthorized("Token de renovación vencido o revocado");
        }
        if (!almacenado.getDesarrollador().isActivo()) {
            throw ApiException.unauthorized("La cuenta está desactivada");
        }
        return almacenado;
    }

    private Sesion emitirSesion(Desarrollador desarrollador) {
        String accessToken = jwtService.generarAccessToken(
                desarrollador.getId(), desarrollador.getNombre(), desarrollador.getCorreo(),
                desarrollador.getRol());
        String refreshToken = Tokens.nuevoRefreshToken();
        RefreshToken entidad = new RefreshToken(
                desarrollador,
                Tokens.sha256(refreshToken),
                Instant.now().plus(properties.jwt().refreshTtl()));
        refreshTokenRepository.save(entidad);
        return new Sesion(accessToken, refreshToken, jwtService.accessTtlSegundos(), desarrollador);
    }

    private void validarPassword(String password) {
        if (password == null || password.length() < 8) {
            throw ApiException.badRequest("La contraseña debe tener al menos 8 caracteres");
        }
        if (!MAYUSCULA.matcher(password).find()) {
            throw ApiException.badRequest("La contraseña debe incluir al menos una mayúscula");
        }
        if (!MINUSCULA.matcher(password).find()) {
            throw ApiException.badRequest("La contraseña debe incluir al menos una minúscula");
        }
        if (!DIGITO.matcher(password).find()) {
            throw ApiException.badRequest("La contraseña debe incluir al menos un dígito");
        }
    }
}
