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
    void registroValidoActivaRamasSinCambiarPropietario() {
        Desarrollador usuario = usuario("registro@example.com");
        Proyecto proyecto = proyecto("Registro válido", usuario);

        AutorizacionResponse respuesta = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("registro"), "main", "develop"));

        assertThat(respuesta.estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
        assertThat(respuesta.fecha()).isEqualTo(HOY);
        assertThat(respuesta.fechaVencimiento()).isEqualTo(HOY.plusMonths(3));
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
        Desarrollador usuario = usuario("documento@example.com");
        Proyecto proyecto = proyecto("Documento", usuario);

        DatosAutorizacion vacio = new DatosAutorizacion(
                new DocumentoPdf(new byte[0], "vacio.pdf", "application/pdf"), List.of("main"));
        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(), vacio))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("PDF firmado");

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                new DatosAutorizacion(new DocumentoPdf("no soy pdf".getBytes(StandardCharsets.US_ASCII),
                        "falso.pdf", "application/pdf"), List.of("main"))))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("firma PDF");

        assertThat(autorizacionRepository.countByProyectoId(proyecto.getId())).isZero();
        assertThat(proyectoRepository.findById(proyecto.getId()).orElseThrow().getPropietario().getId())
                .isEqualTo(usuario.getId());
    }

    @Test
    void ramaYaCubiertaRechazaElRegistro() {
        Desarrollador usuario = usuario("solape@example.com");
        Proyecto proyecto = proyecto("Solape", usuario);
        autorizacionService.registrar(proyecto.getId(), usuario.getId(), datos(pdf("uno"), "main"));

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("dos"), "main")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("main")
                .hasMessageContaining("cubierta");

        assertThat(autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("tres"), "release")).ramas()).containsExactly("release");
    }

    @Test
    void renovacionExigeLasMismasRamasYMarcaLaAnterior() {
        Desarrollador usuario = usuario("renovacion@example.com");
        Proyecto proyecto = proyecto("Renovación", usuario);
        AutorizacionResponse anterior = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("anterior"), "main", "develop"));

        assertThatThrownBy(() -> autorizacionService.renovar(proyecto.getId(), anterior.id(),
                usuario.getId(), datos(pdf("distinta"), "main")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("mismas ramas");
        assertThat(autorizacionService.obtener(proyecto.getId(), anterior.id(), usuario.getId()).estado())
                .isEqualTo(EstadoAutorizacion.ACTIVA);

        AutorizacionResponse nueva = autorizacionService.renovar(proyecto.getId(), anterior.id(),
                usuario.getId(), datos(pdf("nueva"), "main", "develop"));

        assertThat(nueva.estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
        assertThat(nueva.fechaVencimiento()).isEqualTo(HOY.plusMonths(3));
        assertThat(autorizacionService.obtener(proyecto.getId(), anterior.id(), usuario.getId()).estado())
                .isEqualTo(EstadoAutorizacion.RENOVADA);
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(anterior.id()))
                .allMatch(rama -> !rama.isActiva());
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(nueva.id()))
                .allMatch(AutorizacionRama::isActiva);
        assertThatThrownBy(() -> autorizacionService.renovar(proyecto.getId(), anterior.id(),
                usuario.getId(), datos(pdf("otra"), "main", "develop")))
                .isInstanceOf(ApiException.class)
                .hasMessageContaining("ACTIVA");
        assertThat(events.stream(AutorizacionRenovada.class).count()).isEqualTo(1);
    }

    @Test
    void renovacionConRamasRepetidasLasNormaliza() {
        Desarrollador usuario = usuario("repetidas@example.com");
        Proyecto proyecto = proyecto("Repetidas", usuario);
        AutorizacionResponse anterior = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("repetidas-uno"), "main", "develop"));

        AutorizacionResponse nueva = autorizacionService.renovar(proyecto.getId(), anterior.id(),
                usuario.getId(), datos(pdf("repetidas-dos"), "main", "main", " develop ", "develop"));

        assertThat(nueva.ramas()).containsExactlyInAnyOrder("main", "develop");
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(nueva.id()))
                .allMatch(AutorizacionRama::isActiva);
    }

    @Test
    void revocacionLiberaRamasParaUnaNuevaAutorizacion() {
        Desarrollador usuario = usuario("revocacion@example.com");
        Proyecto proyecto = proyecto("Revocación", usuario);
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("revocada"), "main"));

        AutorizacionResponse revocada = autorizacionService.revocar(proyecto.getId(), autorizacion.id(),
                usuario.getId());

        assertThat(revocada.estado()).isEqualTo(EstadoAutorizacion.REVOCADA);
        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(autorizacion.id()))
                .allMatch(rama -> !rama.isActiva());
        assertThat(autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("nueva"), "main")).estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
        assertThat(events.stream(AutorizacionRevocada.class).count()).isEqualTo(1);
    }

    @Test
    void revisorTieneAccesoDeSoloLecturaYAjenoNoAccede() {
        Desarrollador propietario = usuario("propietario@example.com");
        Proyecto proyecto = proyecto("Acceso", propietario);
        Desarrollador revisor = usuario("revisor@example.com");
        Desarrollador ajeno = usuario("ajeno@example.com");
        proyecto.agregarRevisor(revisor);
        proyectoRepository.saveAndFlush(proyecto);
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(),
                propietario.getId(), datos(pdf("acceso"), "main"));

        assertThat(autorizacionService.listar(proyecto.getId(), revisor.getId())).hasSize(1);
        assertThat(autorizacionService.obtener(proyecto.getId(), autorizacion.id(), revisor.getId())
                .puedeGestionar()).isFalse();
        assertThat(autorizacionService.documento(proyecto.getId(), autorizacion.id(), revisor.getId()))
                .isNotEmpty();

        assertThatThrownBy(() -> autorizacionService.registrar(proyecto.getId(), revisor.getId(),
                datos(pdf("revisor"), "release")))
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
        Desarrollador usuario = usuario("integridad@example.com");
        Proyecto proyecto = proyecto("Integridad", usuario);
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("integridad"), "main"));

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
        Desarrollador usuario = usuario("vencimiento@example.com");
        Proyecto proyecto = proyecto("Vencimiento", usuario);
        AutorizacionResponse autorizacion = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("vence"), "main", "develop"));

        jdbcTemplate.update("update autorizacion set fecha_vencimiento = ? where id = ?",
                HOY.minusDays(1), autorizacion.id());
        entityManager.clear();

        assertThat(autorizacionService.listar(proyecto.getId(), usuario.getId()).get(0).estado())
                .isEqualTo(EstadoAutorizacion.VENCIDA);
        assertThat(autorizacionService.ramaCubierta(proyecto.getId(), "main", HOY)).isFalse();
        assertThat(autorizacionService.pullRequestCubierto(proyecto.getId(), "main", "develop", HOY)).isFalse();
        assertThat(events.stream(AutorizacionVencida.class).count()).isEqualTo(1);

        assertThat(autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("reactivada"), "main")).estado()).isEqualTo(EstadoAutorizacion.ACTIVA);
    }

    @Test
    void coberturaEvaluaPushYPullRequest() {
        Desarrollador usuario = usuario("cobertura@example.com");
        Proyecto proyecto = proyecto("Cobertura", usuario);
        autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                datos(pdf("cobertura"), "main", "develop"));

        assertThat(autorizacionService.ramaCubierta(proyecto.getId(), "main", HOY)).isTrue();
        assertThat(autorizacionService.ramaCubierta(proyecto.getId(), "feature", HOY)).isFalse();
        assertThat(autorizacionService.pullRequestCubierto(proyecto.getId(), "main", "develop", HOY)).isTrue();
        assertThat(autorizacionService.pullRequestCubierto(proyecto.getId(), "main", "feature", HOY)).isFalse();
    }

    @Test
    void endpointsRespondenConLosCodigosEsperados() throws Exception {
        Desarrollador propietario = usuario("api@example.com");
        Proyecto proyecto = proyecto("API", propietario);
        Desarrollador revisor = usuario("apirevisor@example.com");
        proyecto.agregarRevisor(revisor);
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
                        .param("fecha", "2020-01-01")
                        .param("hashSha256", "0000000000000000000000000000000000000000000000000000000000000000")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.estado").value("ACTIVA"))
                .andExpect(jsonPath("$.fecha").value(HOY.toString()))
                .andExpect(jsonPath("$.fechaVencimiento").value(HOY.plusMonths(3).toString()))
                .andExpect(jsonPath("$.hashSha256").value(Pdf.sha256Hex(pdf("api"))))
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
    void elListadoDeProyectosSoloIncluyePropiosYComoRevisor() throws Exception {
        Desarrollador usuario = usuario("listado@example.com");
        Desarrollador otro = usuario("listado-otro@example.com");
        Proyecto propio = proyecto("Propio", usuario);
        Proyecto ajeno = proyecto("Ajeno", otro);
        Proyecto compartido = proyecto("Compartido", otro);
        compartido.agregarRevisor(usuario);
        proyectoRepository.saveAllAndFlush(List.of(propio, ajeno, compartido));
        String token = token("listado@example.com");

        JsonNode cuerpo = objectMapper.readTree(mockMvc.perform(get("/api/proyectos")
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString());

        assertThat(cuerpo.findValuesAsText("rolActual")).contains("PROPIETARIO", "REVISOR");
        assertThat(cuerpo.findValuesAsText("rolActual")).doesNotContain("DISPONIBLE");
        assertThat(cuerpo.findValuesAsText("nombre")).contains("Propio", "Compartido");
        assertThat(cuerpo.findValuesAsText("nombre")).doesNotContain("Ajeno");
    }

    private Desarrollador usuario(String correo) {
        return authService.registrar(new RegistroRequest("Usuario " + correo, correo, "Secreta123"));
    }

    private Proyecto proyecto(String nombre, Desarrollador propietario) {
        return proyectoRepository.save(new Proyecto(nombre,
                "https://example.com/" + nombre.replace(' ', '-'), "Java", propietario));
    }

    private String token(String correo) {
        return authService.login(new LoginRequest(correo, "Secreta123")).accessToken();
    }

    private byte[] pdf(String marca) {
        return ("%PDF-1.4\n" + marca + "\n%%EOF").getBytes(StandardCharsets.US_ASCII);
    }

    private DatosAutorizacion datos(byte[] contenido, String... ramas) {
        return new DatosAutorizacion(
                new DocumentoPdf(contenido, "autorizacion.pdf", "application/pdf"),
                List.of(ramas));
    }
}
