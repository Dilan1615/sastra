package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;

public record RevisorResponse(Long id, String nombre, String correo) {

    public static RevisorResponse desde(Desarrollador desarrollador) {
        return new RevisorResponse(desarrollador.getId(), desarrollador.getNombre(),
                desarrollador.getCorreo());
    }
}
