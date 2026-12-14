package com.sastra.api.autorizaciones;

import static org.assertj.core.api.Assertions.assertThat;

import com.sastra.api.auth.AuthService;
import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.RegistroRequest;
import com.sastra.api.error.ApiException;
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
class ProyectosConcurrentesTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private ProyectoService proyectoService;

    @Autowired
    private ProyectoRepository proyectoRepository;

    @Autowired
    private AuthService authService;

    @Test
    void dosAltasSimultaneasConLaMismaUrlSoloUnaGana() throws Exception {
        Desarrollador usuario = authService.registrar(
                new RegistroRequest("Alta concurrente", "alta-concurrente@example.com", "Secreta123"));
        ProyectoRequest request = new ProyectoRequest(
                "Concurrente", "https://example.com/concurrente-alta", "Java");

        List<Object> resultados = enParalelo(
                () -> proyectoService.crear(request, usuario.getId()),
                () -> proyectoService.crear(request, usuario.getId()));

        assertThat(resultados.stream().filter(ProyectoResponse.class::isInstance)).hasSize(1);
        assertThat(resultados.stream().filter(ProyectosConcurrentesTest::esConflicto)).hasSize(1);
        assertThat(proyectoRepository.existsByUrlRepositorio("https://example.com/concurrente-alta"))
                .isTrue();
        assertThat(proyectoRepository.findAll().stream()
                .filter(proyecto -> proyecto.getUrlRepositorio().equals("https://example.com/concurrente-alta")))
                .hasSize(1);
    }

    @Test
    void dosAsignacionesSimultaneasDelMismoRevisorSonIdempotentes() throws Exception {
        Desarrollador propietario = authService.registrar(
                new RegistroRequest("Propietario", "concurrente-propietario@example.com", "Secreta123"));
        Desarrollador revisor = authService.registrar(
                new RegistroRequest("Revisor", "concurrente-revisor@example.com", "Secreta123"));
        Proyecto proyecto = proyectoRepository.save(new Proyecto(
                "Revisores concurrentes", "https://example.com/revisores-concurrentes", "Java", propietario));
        RevisorRequest request = new RevisorRequest(revisor.getCorreo());

        List<Object> resultados = enParalelo(
                () -> proyectoService.asignarRevisor(proyecto.getId(), request, propietario.getId()),
                () -> proyectoService.asignarRevisor(proyecto.getId(), request, propietario.getId()));

        assertThat(resultados).allMatch(ProyectoService.ResultadoAsignacion.class::isInstance);
        assertThat(resultados.stream()
                .map(ProyectoService.ResultadoAsignacion.class::cast)
                .filter(ProyectoService.ResultadoAsignacion::creado)).hasSize(1);
        assertThat(proyectoService.listarRevisores(proyecto.getId(), propietario.getId()))
                .extracting(RevisorResponse::id)
                .containsExactly(revisor.getId());
    }

    private static boolean esConflicto(Object resultado) {
        if (resultado instanceof ApiException excepcion) {
            return excepcion.getStatus() == HttpStatus.CONFLICT;
        }
        return resultado instanceof DataIntegrityViolationException;
    }

    private List<Object> enParalelo(java.util.concurrent.Callable<Object> primera,
                                    java.util.concurrent.Callable<Object> segunda) throws Exception {
        CountDownLatch listos = new CountDownLatch(2);
        CountDownLatch salida = new CountDownLatch(1);
        ExecutorService pool = Executors.newFixedThreadPool(2);
        try {
            Future<Object> uno = pool.submit(() -> ejecutar(primera, listos, salida));
            Future<Object> dos = pool.submit(() -> ejecutar(segunda, listos, salida));
            listos.await(10, TimeUnit.SECONDS);
            salida.countDown();
            return List.of(uno.get(30, TimeUnit.SECONDS), dos.get(30, TimeUnit.SECONDS));
        } finally {
            pool.shutdownNow();
        }
    }

    private Object ejecutar(java.util.concurrent.Callable<Object> accion,
                            CountDownLatch listos, CountDownLatch salida) {
        try {
            listos.countDown();
            salida.await(10, TimeUnit.SECONDS);
            return accion.call();
        } catch (Exception exception) {
            return exception;
        }
    }
}
