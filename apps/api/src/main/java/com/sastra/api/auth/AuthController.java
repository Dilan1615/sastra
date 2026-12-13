package com.sastra.api.auth;

import com.sastra.api.config.AppProperties;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseCookie;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.CookieValue;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private static final String COOKIE = "refresh_token";
    private static final String COOKIE_PATH = "/api/auth";

    private final AuthService authService;
    private final AppProperties properties;

    public AuthController(AuthService authService, AppProperties properties) {
        this.authService = authService;
        this.properties = properties;
    }

    @PostMapping("/registro")
    @ResponseStatus(HttpStatus.CREATED)
    public UsuarioResponse registro(@Valid @RequestBody RegistroRequest request) {
        return UsuarioResponse.desde(authService.registrar(request));
    }

    @PostMapping("/login")
    public ResponseEntity<TokenResponse> login(@Valid @RequestBody LoginRequest request,
                                               HttpServletResponse response) {
        AuthService.Sesion sesion = authService.login(request);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(sesion.refreshToken()).toString());
        return ResponseEntity.ok(TokenResponse.de(
                sesion.accessToken(), sesion.expiresIn(), sesion.usuario()));
    }

    @PostMapping("/refresh")
    public ResponseEntity<TokenResponse> refresh(
            @CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        AuthService.Sesion sesion = authService.renovar(refreshToken);
        response.addHeader(HttpHeaders.SET_COOKIE, cookie(sesion.refreshToken()).toString());
        return ResponseEntity.ok(TokenResponse.de(
                sesion.accessToken(), sesion.expiresIn(), sesion.usuario()));
    }

    @PostMapping("/logout")
    public ResponseEntity<Void> logout(
            @CookieValue(name = COOKIE, required = false) String refreshToken,
            HttpServletResponse response) {
        authService.cerrarSesion(refreshToken);
        response.addHeader(HttpHeaders.SET_COOKIE, cookieBuilder("").maxAge(0L).build().toString());
        return ResponseEntity.noContent().build();
    }

    private ResponseCookie.ResponseCookieBuilder cookieBuilder(String value) {
        return ResponseCookie.from(COOKIE, value)
                .httpOnly(true)
                .secure(properties.auth().cookieSecure())
                .sameSite("Strict")
                .path(COOKIE_PATH);
    }

    private ResponseCookie cookie(String value) {
        return cookieBuilder(value).maxAge(properties.jwt().refreshTtl()).build();
    }
}
