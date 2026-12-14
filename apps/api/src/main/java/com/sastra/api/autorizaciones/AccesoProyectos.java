package com.sastra.api.autorizaciones;

import com.sastra.api.error.ApiException;
import org.springframework.stereotype.Service;

@Service
public class AccesoProyectos {

    public RolProyecto rol(Proyecto proyecto, Long usuarioId) {
        if (proyecto.getPropietario() == null) {
            throw ApiException.notFound("El proyecto no existe en el flujo vigente");
        }
        if (proyecto.esPropietario(usuarioId)) {
            return RolProyecto.PROPIETARIO;
        }
        if (proyecto.esRevisor(usuarioId)) {
            return RolProyecto.REVISOR;
        }
        throw ApiException.forbidden("No tiene acceso a este proyecto");
    }

    public Proyecto exigirLectura(Proyecto proyecto, Long usuarioId) {
        rol(proyecto, usuarioId);
        return proyecto;
    }

    public Proyecto exigirGestion(Proyecto proyecto, Long usuarioId) {
        RolProyecto rol = rol(proyecto, usuarioId);
        if (rol == RolProyecto.REVISOR) {
            throw ApiException.forbidden("El revisor solo tiene acceso de lectura");
        }
        return proyecto;
    }
}
