package com.sastra.api.autorizaciones;

import com.sastra.api.security.UsuarioActual;
import jakarta.validation.Valid;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/proyectos")
public class ProyectoController {

    private final ProyectoService proyectoService;

    public ProyectoController(ProyectoService proyectoService) {
        this.proyectoService = proyectoService;
    }

    @GetMapping
    public List<ProyectoResponse> listar(Authentication authentication) {
        return proyectoService.listar(UsuarioActual.id(authentication));
    }

    @GetMapping("/{proyectoId}")
    public ProyectoResponse obtener(@PathVariable Long proyectoId, Authentication authentication) {
        return proyectoService.obtener(proyectoId, UsuarioActual.id(authentication));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public ProyectoResponse crear(@Valid @RequestBody ProyectoRequest request,
                                  Authentication authentication) {
        return proyectoService.crear(request, UsuarioActual.id(authentication));
    }

    @PutMapping("/{proyectoId}")
    public ProyectoResponse editar(@PathVariable Long proyectoId,
                                   @Valid @RequestBody ProyectoRequest request,
                                   Authentication authentication) {
        return proyectoService.editar(proyectoId, request, UsuarioActual.id(authentication));
    }

    @GetMapping("/{proyectoId}/revisores")
    public List<RevisorResponse> revisores(@PathVariable Long proyectoId,
                                           Authentication authentication) {
        return proyectoService.listarRevisores(proyectoId, UsuarioActual.id(authentication));
    }

    @PostMapping("/{proyectoId}/revisores")
    public ResponseEntity<RevisorResponse> asignarRevisor(@PathVariable Long proyectoId,
                                                          @Valid @RequestBody RevisorRequest request,
                                                          Authentication authentication) {
        ProyectoService.ResultadoAsignacion resultado = proyectoService.asignarRevisor(
                proyectoId, request, UsuarioActual.id(authentication));
        HttpStatus estado = resultado.creado() ? HttpStatus.CREATED : HttpStatus.OK;
        return ResponseEntity.status(estado).body(resultado.revisor());
    }

    @DeleteMapping("/{proyectoId}/revisores/{desarrolladorId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void quitarRevisor(@PathVariable Long proyectoId,
                              @PathVariable Long desarrolladorId,
                              Authentication authentication) {
        proyectoService.quitarRevisor(proyectoId, desarrolladorId,
                UsuarioActual.id(authentication));
    }
}
