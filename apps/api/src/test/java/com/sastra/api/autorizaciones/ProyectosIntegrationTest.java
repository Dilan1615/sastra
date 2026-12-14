package com.sastra.api.autorizaciones;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sastra.api.auth.AuthService;
import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.DesarrolladorRepository;
import com.sastra.api.auth.LoginRequest;
import com.sastra.api.auth.RegistroRequest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.testcontainers.service.connection.ServiceConnection;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

@SpringBootTest
@AutoConfigureMockMvc
@Testcontainers
@Transactional
class ProyectosIntegrationTest {

    @Container
    @ServiceConnection
    static PostgreSQLContainer<?> postgres = new PostgreSQLContainer<>("postgres:16-alpine");

    @Autowired
    private ProyectoService proyectoService;

    @Autowired
    private ProyectoRepository proyectoRepository;

    @Autowired
    private AuthService authService;

    @Autowired
    private DesarrolladorRepository desarrolladorRepository;

    @Autowired
    private MockMvc mockMvc;

    @Test
    void altaValidaAsignaPropietarioYRechazaUrlDuplicada() throws Exception {
        Desarrollador usuario = usuario("alta@example.com");
        String token = token("alta@example.com");

        mockMvc.perform(post("/api/proyectos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Nuevo proyecto",
                                 "urlRepositorio":"https://github.com/ejemplo/nuevo",
                                 "tecnologia":"Java"}
                                """)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.nombre").value("Nuevo proyecto"))
                .andExpect(jsonPath("$.propietarioId").value(usuario.getId()))
                .andExpect(jsonPath("$.propietarioNombre").value(usuario.getNombre()))
                .andExpect(jsonPath("$.rolActual").value("PROPIETARIO"))
                .andExpect(jsonPath("$.puedeGestionar").value(true))
                .andExpect(jsonPath("$.revisores").isEmpty());

        mockMvc.perform(post("/api/proyectos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Duplicado",
                                 "urlRepositorio":"https://github.com/ejemplo/nuevo",
                                 "tecnologia":"Java"}
                                """)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isConflict());
    }

    @Test
    void altaRechazaDatosInvalidosYSinSesion() throws Exception {
        Desarrollador usuario = usuario("validacion@example.com");
        String token = token("validacion@example.com");

        mockMvc.perform(post("/api/proyectos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","urlRepositorio":"no-es-url","tecnologia":""}
                                """))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/proyectos")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"","urlRepositorio":"no-es-url","tecnologia":""}
                                """)
                        .header("Authorization", "Bearer " + token))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errores.nombre").exists())
                .andExpect(jsonPath("$.errores.urlRepositorio").exists())
                .andExpect(jsonPath("$.errores.tecnologia").exists());

        assertThat(proyectoService.listar(usuario.getId())).isEmpty();
    }

    @Test
    void editarSoloLoPuedeElPropietario() throws Exception {
        Desarrollador propietario = usuario("edita@example.com");
        Desarrollador revisor = usuario("edita-revisor@example.com");
        Desarrollador ajeno = usuario("edita-ajeno@example.com");
        Proyecto proyecto = proyecto("Editable", propietario);
        proyecto.agregarRevisor(revisor);
        proyectoService.asignarRevisor(proyecto.getId(),
                new RevisorRequest(revisor.getCorreo()), propietario.getId());

        mockMvc.perform(put("/api/proyectos/{id}", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Editado",
                                 "urlRepositorio":"https://example.com/editado",
                                 "tecnologia":"Kotlin"}
                                """)
                        .header("Authorization", "Bearer " + token(propietario.getCorreo())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.nombre").value("Editado"))
                .andExpect(jsonPath("$.tecnologia").value("Kotlin"))
                .andExpect(jsonPath("$.propietarioId").value(propietario.getId()));

        mockMvc.perform(put("/api/proyectos/{id}", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Revisor",
                                 "urlRepositorio":"https://example.com/revisor",
                                 "tecnologia":"Java"}
                                """)
                        .header("Authorization", "Bearer " + token(revisor.getCorreo())))
                .andExpect(status().isForbidden());

        mockMvc.perform(put("/api/proyectos/{id}", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Ajeno",
                                 "urlRepositorio":"https://example.com/ajeno",
                                 "tecnologia":"Java"}
                                """)
                        .header("Authorization", "Bearer " + token(ajeno.getCorreo())))
                .andExpect(status().isForbidden());

        Proyecto otro = proyecto("Otro", ajeno);
        mockMvc.perform(put("/api/proyectos/{id}", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"nombre":"Editado",
                                 "urlRepositorio":"%s",
                                 "tecnologia":"Java"}
                                """.formatted(otro.getUrlRepositorio()))
                        .header("Authorization", "Bearer " + token(propietario.getCorreo())))
                .andExpect(status().isConflict());
    }

    @Test
    void gestionDeRevisoresEsExclusivaDelPropietario() throws Exception {
        Desarrollador propietario = usuario("revisores@example.com");
        Desarrollador revisor = usuario("revisor-asignado@example.com");
        Desarrollador ajeno = usuario("revisores-ajeno@example.com");
        Desarrollador inactivo = usuario("revisores-inactivo@example.com");
        inactivo.setActivo(false);
        desarrolladorRepository.saveAndFlush(inactivo);
        Proyecto proyecto = proyecto("Con revisores", propietario);
        String tokenPropietario = token(propietario.getCorreo());
        String tokenRevisor = token(revisor.getCorreo());
        String tokenAjeno = token(ajeno.getCorreo());

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(revisor.getCorreo()))
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(revisor.getId()))
                .andExpect(jsonPath("$.correo").value(revisor.getCorreo()));

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(revisor.getCorreo()))
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isOk());

        mockMvc.perform(get("/api/proyectos/{id}/revisores", proyecto.getId())
                        .header("Authorization", "Bearer " + tokenRevisor))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].id").value(revisor.getId()));

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(propietario.getCorreo()))
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"inexistente@example.com"}
                                """)
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isNotFound());

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(inactivo.getCorreo()))
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isBadRequest());

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(ajeno.getCorreo()))
                        .header("Authorization", "Bearer " + tokenRevisor))
                .andExpect(status().isForbidden());

        mockMvc.perform(post("/api/proyectos/{id}/revisores", proyecto.getId())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"correo":"%s"}
                                """.formatted(revisor.getCorreo()))
                        .header("Authorization", "Bearer " + tokenAjeno))
                .andExpect(status().isForbidden());

        mockMvc.perform(get("/api/proyectos/{id}/revisores", proyecto.getId())
                        .header("Authorization", "Bearer " + tokenAjeno))
                .andExpect(status().isForbidden());

        mockMvc.perform(delete("/api/proyectos/{id}/revisores/{desarrolladorId}",
                        proyecto.getId(), revisor.getId())
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isNoContent());

        mockMvc.perform(get("/api/proyectos/{id}/revisores", proyecto.getId())
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$").isEmpty());

        mockMvc.perform(delete("/api/proyectos/{id}/revisores/{desarrolladorId}",
                        proyecto.getId(), revisor.getId())
                        .header("Authorization", "Bearer " + tokenPropietario))
                .andExpect(status().isNotFound());
    }

    @Test
    void revisorVeElProyectoSinPoderGestionarlo() throws Exception {
        Desarrollador propietario = usuario("lectura@example.com");
        Desarrollador revisor = usuario("lectura-revisor@example.com");
        Desarrollador ajeno = usuario("lectura-ajeno@example.com");
        Proyecto proyecto = proyecto("Solo lectura", propietario);
        proyectoService.asignarRevisor(proyecto.getId(),
                new RevisorRequest(revisor.getCorreo()), propietario.getId());

        mockMvc.perform(get("/api/proyectos/{id}", proyecto.getId())
                        .header("Authorization", "Bearer " + token(revisor.getCorreo())))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.rolActual").value("REVISOR"))
                .andExpect(jsonPath("$.puedeGestionar").value(false));

        mockMvc.perform(get("/api/proyectos/{id}", proyecto.getId())
                        .header("Authorization", "Bearer " + token(ajeno.getCorreo())))
                .andExpect(status().isForbidden());
    }

    private Desarrollador usuario(String correo) {
        return authService.registrar(new RegistroRequest("Usuario " + correo, correo, "Secreta123"));
    }

    private Proyecto proyecto(String nombre, Desarrollador propietario) {
        return proyectoRepository.save(new Proyecto(nombre,
                "https://example.com/" + nombre.toLowerCase().replace(' ', '-'), "Java", propietario));
    }

    private String token(String correo) {
        return authService.login(new LoginRequest(correo, "Secreta123")).accessToken();
    }
}
