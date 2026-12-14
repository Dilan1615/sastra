package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;
import java.util.Comparator;
import java.util.List;

public record ProyectoResponse(Long id, String nombre, String urlRepositorio, String tecnologia,
                               Long propietarioId, String propietarioNombre, RolProyecto rolActual,
                               boolean puedeGestionar, long autorizaciones,
                               List<RevisorResponse> revisores) {

    public static ProyectoResponse desde(Proyecto proyecto, RolProyecto rol, long autorizaciones) {
        Desarrollador propietario = proyecto.getPropietario();
        List<RevisorResponse> revisores = proyecto.getRevisores().stream()
                .sorted(Comparator.comparing(Desarrollador::getNombre))
                .map(RevisorResponse::desde)
                .toList();
        return new ProyectoResponse(proyecto.getId(), proyecto.getNombre(), proyecto.getUrlRepositorio(),
                proyecto.getTecnologia(), propietario.getId(), propietario.getNombre(), rol,
                rol == RolProyecto.PROPIETARIO, autorizaciones, revisores);
    }
}
