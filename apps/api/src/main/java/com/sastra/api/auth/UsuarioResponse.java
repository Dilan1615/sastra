package com.sastra.api.auth;

public record UsuarioResponse(Long id, String nombre, String correo, String rol) {

    public static UsuarioResponse desde(Desarrollador desarrollador) {
        return new UsuarioResponse(desarrollador.getId(), desarrollador.getNombre(),
                desarrollador.getCorreo(), desarrollador.getRol());
    }
}
