package com.sastra.api.auth;

import com.sastra.api.error.ApiException;
import com.sastra.api.security.UsuarioActual;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/usuarios")
public class UsuarioController {

    private final DesarrolladorRepository desarrolladorRepository;

    public UsuarioController(DesarrolladorRepository desarrolladorRepository) {
        this.desarrolladorRepository = desarrolladorRepository;
    }

    @GetMapping("/me")
    public UsuarioResponse me(Authentication authentication) {
        Long id = UsuarioActual.id(authentication);
        return desarrolladorRepository.findById(id)
                .map(UsuarioResponse::desde)
                .orElseThrow(() -> ApiException.notFound("El usuario no existe"));
    }
}
