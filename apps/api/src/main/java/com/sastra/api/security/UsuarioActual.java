package com.sastra.api.security;

import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.security.oauth2.jwt.Jwt;

public final class UsuarioActual {

    private UsuarioActual() {
    }

    public static Long id(Authentication authentication) {
        if (authentication != null && authentication.getPrincipal() instanceof Jwt jwt) {
            return Long.valueOf(jwt.getSubject());
        }
        throw new AccessDeniedException("No hay un usuario autenticado");
    }
}
