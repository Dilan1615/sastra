package com.sastra.api.autorizaciones;

import com.sastra.api.error.ApiException;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProyectoService {

    private final ProyectoRepository proyectoRepository;
    private final AutorizacionRepository autorizacionRepository;
    private final AccesoProyectos acceso;

    public ProyectoService(ProyectoRepository proyectoRepository,
                           AutorizacionRepository autorizacionRepository,
                           AccesoProyectos acceso) {
        this.proyectoRepository = proyectoRepository;
        this.autorizacionRepository = autorizacionRepository;
        this.acceso = acceso;
    }

    @Transactional(readOnly = true)
    public List<ProyectoResponse> listar(Long usuarioId) {
        return proyectoRepository.findAccesibles(usuarioId).stream()
                .map(proyecto -> respuesta(proyecto, usuarioId))
                .toList();
    }

    @Transactional(readOnly = true)
    public ProyectoResponse obtener(Long proyectoId, Long usuarioId) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
        acceso.exigirLectura(proyecto, usuarioId);
        return respuesta(proyecto, usuarioId);
    }

    private ProyectoResponse respuesta(Proyecto proyecto, Long usuarioId) {
        RolProyecto rol = acceso.rol(proyecto, usuarioId);
        long total = autorizacionRepository.countByProyectoId(proyecto.getId());
        return ProyectoResponse.desde(proyecto, rol, total);
    }
}
