package com.sastra.api.auth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sastra.api.error.ApiException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.MediaType;
import org.springframework.test.context.TestPropertySource;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
@TestPropertySource(properties = "spring.flyway.clean-disabled=false")
class AutenticacionIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private AuthService authService;

    @Autowired
    private DesarrolladorRepository desarrolladorRepository;

    @Autowired
    private RefreshTokenRepository refreshTokenRepository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Test
    void elEsquemaArrancaYElCorreoEsUnico() {
        Desarrollador primero = desarrolladorRepository.saveAndFlush(
                new Desarrollador("Ana", "ana@example.com", "hash"));
        assertThat(primero.getId()).isNotNull();

        assertThatThrownBy(() -> desarrolladorRepository.saveAndFlush(
                new Desarrollador("Otra", "ANA@example.com", "hash")))
                .isInstanceOf(DataIntegrityViolationException.class);
    }

    @Test
    void registroValidoGuardaHashYDevuelveCuenta() {
        Desarrollador creado = authService.registrar(
                new RegistroRequest("Ana Pérez", "ana@example.com", "Secreta123"));

        assertThat(creado.getId()).isNotNull();
        assertThat(creado.getCorreo()).isEqualTo("ana@example.com");
        assertThat(creado.getRol()).isEqualTo("DESARROLLADOR");
        assertThat(creado.getPasswordHash()).isNotEqualTo("Secreta123");
    }

    @Test
    void registroConCorreoDuplicadoFalla() {
        authService.registrar(new RegistroRequest("Ana", "ana@example.com", "Secreta123"));

        assertThatThrownBy(() -> authService.registrar(
                new RegistroRequest("Otra", "ANA@example.com", "Secreta123")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("correo");
    }

    @Test
    void registroConPasswordDebilFalla() {
        assertThatThrownBy(() -> authService.registrar(
                new RegistroRequest("Ana", "ana@example.com", "corta")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("8 caracteres");

        assertThatThrownBy(() -> authService.registrar(
                new RegistroRequest("Ana", "ana@example.com", "sinmayusculas1")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("mayúscula");
    }

    @Test
    void loginValidoEmiteAccessYRefreshHasheado() {
        authService.registrar(new RegistroRequest("Ana", "ana@example.com", "Secreta123"));

        AuthService.Sesion sesion = authService.login(
                new LoginRequest("ana@example.com", "Secreta123"));

        assertThat(sesion.accessToken()).isNotBlank();
        assertThat(sesion.refreshToken()).isNotBlank();
        assertThat(sesion.expiresIn()).isEqualTo(900);
        assertThat(refreshTokenRepository.findByTokenHash(Tokens.sha256(sesion.refreshToken())))
                .isPresent();
    }

    @Test
    void loginConCredencialesInvalidasFalla() {
        authService.registrar(new RegistroRequest("Ana", "ana@example.com", "Secreta123"));

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("ana@example.com", "Incorrecta1")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("incorrectos");
        assertThatThrownBy(() -> authService.login(
                new LoginRequest("nadie@example.com", "Secreta123")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("incorrectos");
    }

    @Test
    void loginDeCuentaDesactivadaFalla() {
        Desarrollador creado = authService.registrar(
                new RegistroRequest("Ana", "ana@example.com", "Secreta123"));
        creado.setActivo(false);
        desarrolladorRepository.saveAndFlush(creado);

        assertThatThrownBy(() -> authService.login(
                new LoginRequest("ana@example.com", "Secreta123")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("desactivada");
    }

    @Test
    void renovacionRotaElTokenYRechazaElAnterior() {
        authService.registrar(new RegistroRequest("Ana", "ana@example.com", "Secreta123"));
        AuthService.Sesion inicial = authService.login(
                new LoginRequest("ana@example.com", "Secreta123"));

        AuthService.Sesion renovada = authService.renovar(inicial.refreshToken());

        assertThat(renovada.refreshToken()).isNotEqualTo(inicial.refreshToken());
        assertThatThrownBy(() -> authService.renovar(inicial.refreshToken()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("revocado");
        assertThat(authService.renovar(renovada.refreshToken()).accessToken()).isNotBlank();
    }

    @Test
    void cerrarSesionRevocaElRefresh() {
        authService.registrar(new RegistroRequest("Ana", "ana@example.com", "Secreta123"));
        AuthService.Sesion sesion = authService.login(
                new LoginRequest("ana@example.com", "Secreta123"));

        authService.cerrarSesion(sesion.refreshToken());

        assertThatThrownBy(() -> authService.renovar(sesion.refreshToken()))
                .isInstanceOf(ApiException.class);
    }

    @Test
    void laRutaProtegidaExigeTokenValido() throws Exception {
        authService.registrar(new RegistroRequest("Ana", "ana@example.com", "Secreta123"));

        mockMvc.perform(get("/api/usuarios/me"))
                .andExpect(status().isUnauthorized())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));

        mockMvc.perform(get("/api/usuarios/me").header("Authorization", "Bearer no-es-un-jwt"))
                .andExpect(status().isUnauthorized());

        MvcResult login = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"ana@example.com","password":"Secreta123"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.usuario.rol").value("DESARROLLADOR"))
                .andReturn();

        JsonNode cuerpo = objectMapper.readTree(login.getResponse().getContentAsString());
        String accessToken = cuerpo.get("accessToken").asText();

        mockMvc.perform(get("/api/usuarios/me")
                        .header("Authorization", "Bearer " + accessToken))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.correo").value("ana@example.com"));
    }
}
