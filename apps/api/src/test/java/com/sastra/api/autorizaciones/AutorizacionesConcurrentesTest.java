package com.sastra.api.autorizaciones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.sastra.api.auth.AuthService;
import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.RegistroRequest;
import com.sastra.api.error.ApiException;
import java.nio.charset.StandardCharsets;
import java.time.Clock;
import java.time.LocalDate;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.HttpStatus;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@Testcontainers
class AutorizacionesConcurrentesTest {

    private static final LocalDate HOY = LocalDate.now(Clock.systemUTC());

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

    @Test
    void dosRegistrosSimultaneosDeLaMismaRamaSoloUnoGana() throws Exception {
        Desarrollador usuario = authService.registrar(
                new RegistroRequest("Concurrente", "concurrente@example.com", "Secreta123"));
        Proyecto proyecto = proyectoRepository.save(
                new Proyecto("Concurrente", "https://example.com/concurrente", "Java", usuario));
        DatosAutorizacion datos = new DatosAutorizacion(
                new DocumentoPdf(pdf("concurrente"), "autorizacion.pdf", "application/pdf"),
                List.of("main"));

        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Object> primera = pool.submit(() -> registrar(proyecto.getId(), usuario.getId(), datos, listos, salida));
            Future<Object> segunda = pool.submit(() -> registrar(proyecto.getId(), usuario.getId(), datos, listos, salida));
            listos.await(10, TimeUnit.SECONDS);
            salida.countDown();

            List<Object> resultados = List.of(primera.get(30, TimeUnit.SECONDS), segunda.get(30, TimeUnit.SECONDS));
            long exitos = resultados.stream().filter(AutorizacionResponse.class::isInstance).count();
            long conflictos = resultados.stream()
                    .filter(ApiException.class::isInstance)
                    .map(ApiException.class::cast)
                    .filter(excepcion -> excepcion.getStatus() == HttpStatus.CONFLICT)
                    .count();

            assertThat(exitos).isEqualTo(1);
            assertThat(conflictos).isEqualTo(1);
            assertThat(autorizacionRepository.countByProyectoId(proyecto.getId())).isEqualTo(1);
        } finally {
            pool.shutdownNow();
        }
    }

    @Test
    void elIndiceUnicoImpideDosRamasActivasIguales() {
        Desarrollador usuario = authService.registrar(
                new RegistroRequest("Indice", "indice@example.com", "Secreta123"));
        Proyecto proyecto = proyectoRepository.save(
                new Proyecto("Indice", "https://example.com/indice", "Java", usuario));

        AutorizacionResponse primera = autorizacionService.registrar(proyecto.getId(), usuario.getId(),
                new DatosAutorizacion(new DocumentoPdf(pdf("uno"), "uno.pdf", "application/pdf"),
                        List.of("main")));

        Autorizacion segunda = autorizacionRepository.save(new Autorizacion(
                proyectoRepository.findById(proyecto.getId()).orElseThrow(),
                authService.login(new com.sastra.api.auth.LoginRequest("indice@example.com", "Secreta123")).usuario(),
                HOY, HOY.plusMonths(3), pdf("dos"), Pdf.sha256Hex(pdf("dos"))));

        assertThatThrownBy(() -> ramaRepository.saveAndFlush(
                new AutorizacionRama(segunda, proyecto.getId(), "main")))
                .isInstanceOf(DataIntegrityViolationException.class);

        assertThat(ramaRepository.findByAutorizacionIdOrderByRama(primera.id())).hasSize(1);
    }

    private Object registrar(Long proyectoId, Long usuarioId, DatosAutorizacion datos,
                             CountDownLatch listos, CountDownLatch salida) {
        try {
            listos.countDown();
            salida.await(10, TimeUnit.SECONDS);
            return autorizacionService.registrar(proyectoId, usuarioId, datos);
        } catch (Exception exception) {
            return exception;
        }
    }

    private byte[] pdf(String marca) {
        return ("%PDF-1.4\n" + marca + "\n%%EOF").getBytes(StandardCharsets.US_ASCII);
    }
}
