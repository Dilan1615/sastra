package com.sastra.api.autorizaciones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.sastra.api.auth.AuthService;
import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.LoginRequest;
import com.sastra.api.auth.RegistroRequest;
import com.sastra.api.autorizaciones.eventos.AutorizacionRegistrada;
import com.sastra.api.autorizaciones.eventos.AutorizacionRenovada;
import com.sastra.api.autorizaciones.eventos.AutorizacionRevocada;
import com.sastra.api.autorizaciones.eventos.AutorizacionVencida;
import com.sastra.api.error.ApiException;
import jakarta.persistence.EntityManager;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.context.annotation.Primary;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.event.ApplicationEvents;
import org.springframework.test.context.event.RecordApplicationEvents;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
@RecordApplicationEvents
@Import(AutorizacionesIntegrationTest.RelojFijo.class)
class AutorizacionesIntegrationTest {

    private static final LocalDate HOY = LocalDate.of(2026, 12, 13);

    @TestConfiguration
    static class RelojFijo {

        @Bean
        @Primary
        Clock relojFijo() {
            return Clock.fixed(Instant.parse("2026-12-13T10:00:00Z"), ZoneOffset.UTC);
        }
    }

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private AutorizacionService autorizacionService;

    @Autowired
    private AuthService authService;

    @Autowired
    private ProyectoRepository proyectoRepository;

    @Autowired
    private AutorizacionRepository autorizacionRepository;

    @Autowired
    private AutorizacionRamaRepository ramaRepository;

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Autowired
    private EntityManager entityManager;

    @Autowired
    private ApplicationEvents events;

    @Test
    void registroValidoAsignaPropietarioYActivaRamas() {
        Proyecto proyecto = proyecto("Registro válido");
        Desarrollador usuario = usuario("registro@example.com");

        AutorizacionResponse respuesta = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("registro"), null, "main", "develop"));

        assertThat(respuesta.estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
        assertThat(respuesta.ramas()).containsExactlyInAnyOrder("main", "develop");
        assertThat(respuesta.hashSha256()).isEqualTo(Pdf.sha256Hex(pdf("registro")));
        assertThat(respuesta.puedeGestionar()).isTrue();
        assertThat(proyectoRepository.findById(proyecto.getId()).orElseThrow().getPropietario().getId())
                .isEqualTo(usuario.getId());
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(respuesta.id()))
                .allMatch(AutorizacionRama::isActiva);
        assertThat(events.stream(AutorizacionRegistrada.class).count()).isEqualTo(1);
    }

    @Test
    void documentoFaltanteOAlteradoRechazaElRegistro() {
        Proyecto proyecto = proyecto("Documento");
        Desarrollador usuario = usuario("documento@example.com");

        DatosAutorizacion vacio = new DatosAutorizacion(
                new DocumentoPdf(new byte[0], "vacio.pdf", "application/pdf"), HOY, List.of("main"), null);
        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(), vacio))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("PDF firmado");

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("alterado"), "0000000000000000000000000000000000000000000000000000000000000000", "main")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("hash SHA-256");

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                new DatosAutorizacion(new DocumentoPdf("no soy pdf".getBytes(StandardCharsets.US_ASCII),
                        "falso.pdf", "application/pdf"), HOY, List.of("main"), null)))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("firma PDF");

        assertThat(autorizacionRepository.countByProyectoId(proyecto.getId())).isZero();
        assertThat(proyectoRepository.findById(proyecto.getId()).orElseThrow().getPropietario()).isNull();
    }

    @Test
    void ramaYaCubiertaRechazaElRegistro() {
        Proyecto proyecto = proyecto("Solape");
        Desarrollador usuario = usuario("solape@example.com");
        autorizacionService.registrar(proyecto.getId(), usuario.getId(), datos(pdf("uno"), null, "main"));

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("dos"), null, "main")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("main")
                .hasMessageContaining("cubierta");

        assertThat(autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("tres"), null, "release")).ramas()).containsExactly("release");
    }

    @Test
    void renovacionMarcaLaAnteriorYLiberaYActivaRamas() {
        Proyecto proyecto = proyecto("Renovación");
        Desarrollador usuario = usuario("renovacion@example.com");
        AutorizacionResponse anterior = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("anterior"), null, "main", "develop"));

        AutorizacionResponse nueva = autorizacionService.renovar(proyecto.getId(), anterior.id(),
                usuario.getId(), datos(pdf("nueva"), null, "main", "develop"));

        assertThat(nueva.estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
        assertThat(autorizacionService.obtener(proyecto.getId(), anterior.id(), usuario.getId()).estado())
                .isEqualTo(EstadoAutorizacion.RENOVADA);
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(anterior.id()))
                .allMatch(rama -> !rama.isActiva());
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(nueva.id()))
                .allMatch(AutorizacionRama::isActiva);
        assertThatThrownBy(() -> autorizacionService.renovar(proyecto.getId(), anterior.id(),
                usuario.getId(), datos(pdf("otra"), null, "main")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("ACTIVA");
        assertThat(events.stream(AutorizacionRenovada.class).count()).isEqualTo(1);
    }

    @Test
    void revocacionLiberaRamasParaUnaNuevaAutorizacion() {
        Proyecto proyecto = proyecto("Revocación");
        Desarrollador usuario = usuario("revocacion@example.com");
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("revocada"), null, "main"));

        AutorizacionResponse revocada = autorizacionService.revocar(proyecto.getId(), autorizacion.id(),
                usuario.getId());

        assertThat(revocada.estado()).isEqualTo(EstadoAutorizacion.REVOCADA);
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(autorizacion.id()))
                .allMatch(rama -> !rama.isActiva());
        assertThat(autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("nueva"), null, "main")).estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
        assertThat(events.stream(AutorizacionRevocada.class).count()).isEqualTo(1);
    }

    @Test
    void revisorTieneAccesoDeSoloLecturaYAjenoNoAccede() {
        Proyecto proyecto = proyecto("Acceso");
        Desarrollador propietario = usuario("propietario@example.com");
        Desarrollador revisor = usuario("revisor@example.com");
        Desarrollador ajeno = usuario("ajeno@example.com");
        proyecto.setPropietario(propietario);
        proyecto.getRevisores().add(revisor);
        proyectoRepository.saveAndFlush(proyecto);
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(),
                propietario.getId(), datos(pdf("acceso"), null, "main"));

        assertThat(autorizacionService.listar(proyecto.getId(), revisor.getId())).hasSize(1);
        assertThat(autorizacionService.obtener(proyecto.getId(), autorizacion.id(), revisor.getId())
                .puedeGestionar()).isFalse();
        assertThat(autorizacionService.documento(proyecto.getId(), autorizacion.id(), revisor.getId()))
                .isNotEmpty();

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), revisor.getId(),
                datos(pdf("revisor"), null, "release")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("solo tiene acceso de lectura");
        assertThatThrownBy(() -> autorizacionService.revocar(proyecto.getId(), autorizacion.id(), revisor.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("solo tiene acceso de lectura");
        assertThatThrownBy(() -> autorizacionService.listar(proyecto.getId(), ajeno.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("No tiene acceso");
    }

    @Test
    void descargaVerificadaYDocumentoAlteradoRechazaLaEntrega() {
        Proyecto proyecto = proyecto("Integridad");
        Desarrollador usuario = usuario("integridad@example.com");
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("integridad"), null, "main"));

        assertThat(autorizacionService.documento(proyecto.getId(), autorizacion.id(), usuario.getId()))
                .isEqualTo(pdf("integridad"));

        jdbcTemplate.update("update autorizacion set documento_pdf = ? where id = ?",
                "%PDF-1.4 alterado".getBytes(StandardCharsets.US_ASCII), autorizacion.id());
        entityManager.clear();

        assertThatThrownBy(() -> autorizacionService.documento(proyecto.getId(), autorizacion.id(),
                usuario.getId()))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("SHA-256");
    }

    @Test
    void elVencimientoPerezosoMarcaVencidaYLiberaRamas() {
        Proyecto proyecto = proyecto("Vencimiento");
        Desarrollador usuario = usuario("vencimiento@example.com");
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("vence"), null, "main", "develop"));

        jdbcTemplate.update("update autorizacion set fecha_vencimiento = ? where id = ?",
                HOY.minusDays(1), autorizacion.id());
        entityManager.clear();

        assertThat(autorizacionService.listar(proyecto.getId(), usuario.getId()).get(0).estado())
                .isEqualTo(EstadoAutorizacion.VENCIDA);
        assertThat(autorizacionService.ramaCubierta(proyecto.getId(), "main", HOY)).isFalse();
        assertThat(autorizacionService.pullRequestCubierto(proyecto.getId(), "main", "develop", HOY)).isFalse();
        assertThat(events.stream(AutorizacionVencida.class).count()).isEqualTo(1);

        assertThat(autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("reactivada"), null, "main")).estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
    }

    @Test
    void coberturaEvaluaPushYPullRequest() {
        Proyecto proyecto = proyecto("Cobertura");
        Desarrollador usuario = usuario("cobertura@example.com");
        autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("cobertura"), null, "main", "develop"));

        assertThat(autorizacionService.ramaCubierta(proyecto.getId(), "main", HOY)).isTrue();
        assertThat(autorizacionService.ramaCubierta(proyecto.getId(), "feature", HOY)).isFalse();
        assertThat(autorizacionService.pullRequestCubierto(proyecto.getId(), "main", "develop", HOY)).isTrue();
        assertThat(autorizacionService.pullRequestCubierto(proyecto.getId(), "main", "feature", HOY)).isFalse();
    }

    @Test
    void endpointsRespondenConLosCodigosEsperados() throws Exception {
        Proyecto proyecto = proyecto("API");
        Desarrollador propietario = usuario("api@example.com");
        Desarrollador revisor = usuario("apirevisor@example.com");
        proyecto.getRevisores().add(revisor);
        proyectoRepository.saveAndFlush(proyecto);
        String token = token("api@example.com");
        String tokenRevisor = token("apirevisor@example.com");

        mockMvc.perform(get("/api/proyectos/{id}/autorizaciones", proyecto.getId()))
                .andExpect(status().isUnauthorized());

        MockMultipartFile archivo = new MockMultipartFile(
                "pdf", "autorizacion.pdf", "application/pdf", pdf("api"));
        mockMvc.perform(multipart("/api/proyectos/{id}/autorizaciones", proyecto.getId())
                        .file(archivo)
                        .param("ramas", "main")
                        .param("fecha", HOY.toString())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.ramas[0]").value("main"));

        Long autorizacionId = autorizacionService.listar(proyecto.getId(), propietario.getId()).get(0).id();

        mockMvc.perform(get("/api/proyectos/{id}/autorizaciones", proyecto.getId())
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(autorizacionId));

        mockMvc.perform(get("/api/proyectos/{id}/autorizaciones/{a}", proyecto.getId(), autorizacionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.proyectoId").value(proyecto.getId()));

        mockMvc.perform(get("/api/proyectos/{id}/autorizaciones/{a}/documento",
                        proyecto.getId(), autorizacionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(result -> assertThat(result.getResponse().getContentType())
                        .contains(MediaType.APPLICATION_PDF_VALUE));

        mockMvc.perform(multipart("/api/proyectos/{id}/autorizaciones", proyecto.getId())
                        .file(archivo)
                        .param("ramas", "main")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());

        mockMvc.perform(multipart("/api/proyectos/{id}/autorizaciones", proyecto.getId())
                        .file(archivo)
                        .param("ramas", "release")
                        .header("Authorization", "Bearer " + tokenRevisor))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/proyectos/{id}/autorizaciones", 999999L)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/proyectos/{id}/autorizaciones/{a}/revocar",
                        proyecto.getId(), autorizacionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.estado").value("REVOCADA"));

        mockMvc.perform(post("/api/proyectos/{id}/autorizaciones/{a}/revocar",
                        proyecto.getId(), autorizacionId)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void elListadoDeProyectosIncluyeRolYProyectosDisponibles() throws Exception {
        Desarrollador usuario = usuario("listado@example.com");
        Proyecto propio = proyecto("Propio");
        propio.setPropietario(usuario);
        proyectoRepository.saveAndFlush(propio);
        String token = token("listado@example.com");

        JsonNode cuerpo = objectMapper.readTree(mockMvc.perform(get("/api/proyectos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());

        assertThat(cuerpo.findValuesAsText("rolActual")).contains("PROPIETARIO", "DISPONIBLE");
        assertThat(cuerpo.findValuesAsText("nombre")).contains("Propio");
    }

    private Desarrollador usuario(String correo) {
        return authService.registrar(new RegistroRequest("Usuario " + correo, correo, "Secreta123"));
    }

    private Proyecto proyecto(String nombre) {
        return proyectoRepository.save(new Proyecto(nombre,
                "https://example.com/" + nombre.replace(' ', '-'), "Java"));
    }

    private String token(String correo) {
        return authService.login(new LoginRequest(correo, "Secreta123")).accessToken();
    }

    private byte[] pdf(String marca) {
        return ("%PDF-1.4\n" + marca + "\n%%EOF").getBytes(StandardCharsets.US_ASCII);
    }

    private DatosAutorizacion datos(byte[] contenido, String hash, String... ramas) {
        return new DatosAutorizacion(
                new DocumentoPdf(contenido, "autorizacion.pdf", "application/pdf"),
                HOY, List.of(ramas), hash);
    }
}
