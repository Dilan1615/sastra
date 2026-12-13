package com.sastra.api.autorizaciones;

import com.sastra.api.security.UsuarioActual;
import java.util.List;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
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
}
