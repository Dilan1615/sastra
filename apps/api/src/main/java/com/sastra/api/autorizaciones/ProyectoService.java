package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.DesarrolladorRepository;
import com.sastra.api.error.ApiException;
import java.util.Comparator;
import java.util.List;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProyectoService {

    private final ProyectoRepository proyectoRepository;
    private final AutorizacionRepository autorizacionRepository;
    private final DesarrolladorRepository desarrolladorRepository;
    private final AccesoProyectos acceso;

    public ProyectoService(ProyectoRepository proyectoRepository,
                           AutorizacionRepository autorizacionRepository,
                           DesarrolladorRepository desarrolladorRepository,
                           AccesoProyectos acceso) {
        this.proyectoRepository = proyectoRepository;
        this.autorizacionRepository = autorizacionRepository;
        this.desarrolladorRepository = desarrolladorRepository;
        this.acceso = acceso;
    }

    public record ResultadoAsignacion(RevisorResponse revisor, boolean creado) {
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

    @Transactional
    public ProyectoResponse crear(ProyectoRequest request, Long usuarioId) {
        Desarrollador propietario = desarrolladorRepository.findById(usuarioId)
                .orElseThrow(() -> ApiException.unauthorized("El usuario no existe"));
        String url = normalizar(request.urlRepositorio());
        if (proyectoRepository.existsByUrlRepositorio(url)) {
            throw ApiException.conflict("Ya existe un proyecto con esa URL de repositorio");
        }
        Proyecto proyecto = new Proyecto(normalizar(request.nombre()), url,
                normalizar(request.tecnologia()), propietario);
        proyectoRepository.save(proyecto);
        return respuesta(proyecto, usuarioId);
    }

    @Transactional
    public ProyectoResponse editar(Long proyectoId, ProyectoRequest request, Long usuarioId) {
        Proyecto proyecto = bloquearProyecto(proyectoId);
        acceso.exigirGestion(proyecto, usuarioId);
        String url = normalizar(request.urlRepositorio());
        if (proyectoRepository.existsByUrlRepositorioAndIdNot(url, proyectoId)) {
            throw ApiException.conflict("Ya existe un proyecto con esa URL de repositorio");
        }
        proyecto.actualizar(normalizar(request.nombre()), url, normalizar(request.tecnologia()));
        proyectoRepository.save(proyecto);
        return respuesta(proyecto, usuarioId);
    }

    @Transactional(readOnly = true)
    public List<RevisorResponse> listarRevisores(Long proyectoId, Long usuarioId) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
        acceso.exigirLectura(proyecto, usuarioId);
        return revisores(proyecto);
    }

    @Transactional
    public ResultadoAsignacion asignarRevisor(Long proyectoId, RevisorRequest request, Long usuarioId) {
        Proyecto proyecto = bloquearProyecto(proyectoId);
        acceso.exigirGestion(proyecto, usuarioId);
        String correo = normalizar(request.correo()).toLowerCase();
        Desarrollador revisor = desarrolladorRepository.findByCorreoIgnoreCase(correo)
                .orElseThrow(() -> ApiException.notFound("La cuenta no existe"));
        if (!revisor.isActivo()) {
            throw ApiException.badRequest("La cuenta está desactivada");
        }
        if (revisor.getId().equals(proyecto.getPropietario().getId())) {
            throw ApiException.badRequest(
                    "El propietario ya tiene acceso total y no puede asignarse como revisor");
        }
        if (proyecto.esRevisor(revisor.getId())) {
            return new ResultadoAsignacion(RevisorResponse.desde(revisor), false);
        }
        proyecto.agregarRevisor(revisor);
        proyectoRepository.save(proyecto);
        return new ResultadoAsignacion(RevisorResponse.desde(revisor), true);
    }

    @Transactional
    public void quitarRevisor(Long proyectoId, Long desarrolladorId, Long usuarioId) {
        Proyecto proyecto = bloquearProyecto(proyectoId);
        acceso.exigirGestion(proyecto, usuarioId);
        Desarrollador revisor = proyecto.getRevisores().stream()
                .filter(asignado -> asignado.getId().equals(desarrolladorId))
                .findFirst()
                .orElseThrow(() -> ApiException.notFound("La asignación de revisor no existe"));
        proyecto.quitarRevisor(revisor);
        proyectoRepository.save(proyecto);
    }

    private Proyecto bloquearProyecto(Long proyectoId) {
        return proyectoRepository.findByIdForUpdate(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
    }

    private ProyectoResponse respuesta(Proyecto proyecto, Long usuarioId) {
        RolProyecto rol = acceso.rol(proyecto, usuarioId);
        long total = autorizacionRepository.countByProyectoId(proyecto.getId());
        return ProyectoResponse.desde(proyecto, rol, total);
    }

    private List<RevisorResponse> revisores(Proyecto proyecto) {
        return proyecto.getRevisores().stream()
                .sorted(Comparator.comparing(Desarrollador::getNombre))
                .map(RevisorResponse::desde)
                .toList();
    }

    private String normalizar(String valor) {
        return valor == null ? null : valor.trim();
    }
}
