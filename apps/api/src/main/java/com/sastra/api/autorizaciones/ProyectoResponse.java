package com.sastra.api.autorizaciones;

import java.util.List;

public record ProyectoResponse(Long id, String nombre, String urlRepositorio, String tecnologia,
                               Long propietarioId, String propietarioNombre, RolProyecto rolActual,
                               boolean puedeGestionar, long autorizaciones) {

    public static ProyectoResponse desde(Proyecto proyecto, RolProyecto rol, long autorizaciones) {
        Long propietarioId = proyecto.getPropietario() == null ? null : proyecto.getPropietario().getId();
        String propietarioNombre = proyecto.getPropietario() == null
                ? null : proyecto.getPropietario().getNombre();
        return new ProyectoResponse(proyecto.getId(), proyecto.getNombre(), proyecto.getUrlRepositorio(),
                proyecto.getTecnologia(), propietarioId, propietarioNombre, rol,
                rol != RolProyecto.REVISOR, autorizaciones);
    }
}
