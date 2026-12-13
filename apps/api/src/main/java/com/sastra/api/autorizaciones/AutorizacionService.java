package com.sastra.api.autorizaciones;

import com.sastra.api.auth.Desarrollador;
import com.sastra.api.auth.DesarrolladorRepository;
import com.sastra.api.config.AppProperties;
import com.sastra.api.error.ApiException;
import com.sastra.api.autorizaciones.eventos.AutorizacionRegistrada;
import com.sastra.api.autorizaciones.eventos.AutorizacionRenovada;
import com.sastra.api.autorizaciones.eventos.AutorizacionRevocada;
import com.sastra.api.autorizaciones.eventos.AutorizacionVencida;
import java.time.Clock;
import java.time.LocalDate;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import org.springframework.context.ApplicationEventPublisher;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AutorizacionService {

    private final ProyectoRepository proyectoRepository;
    private final AutorizacionRepository autorizacionRepository;
    private final AutorizacionRamaRepository ramaRepository;
    private final DesarrolladorRepository desarrolladorRepository;
    private final AccesoProyectos acceso;
    private final AppProperties properties;
    private final ApplicationEventPublisher publisher;
    private final Clock clock;

    public AutorizacionService(ProyectoRepository proyectoRepository,
                               AutorizacionRepository autorizacionRepository,
                               AutorizacionRamaRepository ramaRepository,
                               DesarrolladorRepository desarrolladorRepository,
                               AccesoProyectos acceso,
                               AppProperties properties,
                               ApplicationEventPublisher publisher,
                               Clock clock) {
        this.proyectoRepository = proyectoRepository;
        this.autorizacionRepository = autorizacionRepository;
        this.ramaRepository = ramaRepository;
        this.desarrolladorRepository = desarrolladorRepository;
        this.acceso = acceso;
        this.properties = properties;
        this.publisher = publisher;
        this.clock = clock;
    }

    private record DocumentoVerificado(byte[] contenido, String hash) {
    }

    @Transactional
    public AutorizacionResponse registrar(Long proyectoId, Long usuarioId, DatosAutorizacion datos) {
        Proyecto proyecto = bloquearProyecto(proyectoId);
        acceso.exigirGestion(proyecto, usuarioId);
        Desarrollador usuario = desarrollador(usuarioId);

        LocalDate hoy = LocalDate.now(clock);
        List<String> ramas = normalizarRamas(datos.ramas());
        DocumentoVerificado documento = verificarDocumento(datos);
        verificarSolape(proyectoId, ramas, hoy);

        if (proyecto.getPropietario() == null) {
            proyecto.setPropietario(usuario);
        }

        LocalDate fecha = datos.fecha() == null ? hoy : datos.fecha();
        Autorizacion autorizacion = new Autorizacion(proyecto, usuario, fecha, fecha.plusMonths(3),
                documento.contenido(), documento.hash());
        autorizacionRepository.save(autorizacion);
        guardarRamas(autorizacion, proyectoId, ramas);

        publisher.publishEvent(new AutorizacionRegistrada(
                autorizacion.getId(), proyectoId, autorizacion.getFechaVencimiento()));
        return respuesta(autorizacion, usuarioId);
    }

    @Transactional
    public AutorizacionResponse renovar(Long proyectoId, Long autorizacionId, Long usuarioId,
                                        DatosAutorizacion datos) {
        Proyecto proyecto = bloquearProyecto(proyectoId);
        acceso.exigirGestion(proyecto, usuarioId);
        Autorizacion anterior = autorizacionRepository.findByIdAndProyectoId(autorizacionId, proyectoId)
                .orElseThrow(() -> ApiException.notFound("La autorización no existe en este proyecto"));
        if (anterior.getEstado() != EstadoAutorizacion.ACTIVA) {
            throw ApiException.conflict("Solo se puede renovar una autorización ACTIVA");
        }

        LocalDate hoy = LocalDate.now(clock);
        List<String> ramas = normalizarRamas(datos.ramas());
        DocumentoVerificado documento = verificarDocumento(datos);

        anterior.renovar();
        desactivarRamas(anterior);
        ramaRepository.flush();
        verificarSolape(proyectoId, ramas, hoy);

        LocalDate fecha = datos.fecha() == null ? hoy : datos.fecha();
        Autorizacion nueva = new Autorizacion(proyecto, desarrollador(usuarioId), fecha,
                fecha.plusMonths(3), documento.contenido(), documento.hash());
        autorizacionRepository.save(nueva);
        guardarRamas(nueva, proyectoId, ramas);

        publisher.publishEvent(new AutorizacionRenovada(
                anterior.getId(), nueva.getId(), proyectoId, nueva.getFechaVencimiento()));
        return respuesta(nueva, usuarioId);
    }

    @Transactional
    public AutorizacionResponse revocar(Long proyectoId, Long autorizacionId, Long usuarioId) {
        Proyecto proyecto = bloquearProyecto(proyectoId);
        acceso.exigirGestion(proyecto, usuarioId);
        Autorizacion autorizacion = autorizacionRepository.findByIdAndProyectoId(autorizacionId, proyectoId)
                .orElseThrow(() -> ApiException.notFound("La autorización no existe en este proyecto"));
        if (autorizacion.getEstado() != EstadoAutorizacion.ACTIVA) {
            throw ApiException.conflict("Solo se puede revocar una autorización ACTIVA");
        }
        autorizacion.revocar();
        desactivarRamas(autorizacion);
        publisher.publishEvent(new AutorizacionRevocada(autorizacion.getId(), proyectoId));
        return respuesta(autorizacion, usuarioId);
    }

    @Transactional
    public List<AutorizacionResponse> listar(Long proyectoId, Long usuarioId) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
        acceso.exigirLectura(proyecto, usuarioId);
        vencerPendientes(proyectoId, LocalDate.now(clock));
        return autorizacionRepository.findByProyectoIdOrderByCreadoEnDesc(proyectoId).stream()
                .map(autorizacion -> respuesta(autorizacion, usuarioId))
                .toList();
    }

    @Transactional
    public AutorizacionResponse obtener(Long proyectoId, Long autorizacionId, Long usuarioId) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
        acceso.exigirLectura(proyecto, usuarioId);
        Autorizacion autorizacion = autorizacionRepository.findByIdAndProyectoId(autorizacionId, proyectoId)
                .orElseThrow(() -> ApiException.notFound("La autorización no existe en este proyecto"));
        if (autorizacion.estaVencida(LocalDate.now(clock))) {
            vencer(autorizacion);
        }
        return respuesta(autorizacion, usuarioId);
    }

    @Transactional
    public byte[] documento(Long proyectoId, Long autorizacionId, Long usuarioId) {
        Proyecto proyecto = proyectoRepository.findById(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
        acceso.exigirLectura(proyecto, usuarioId);
        Autorizacion autorizacion = autorizacionRepository.findByIdAndProyectoId(autorizacionId, proyectoId)
                .orElseThrow(() -> ApiException.notFound("La autorización no existe en este proyecto"));
        byte[] contenido = autorizacion.getDocumentoPdf();
        if (!Pdf.sha256Hex(contenido).equalsIgnoreCase(autorizacion.getHashSha256())) {
            throw new ApiException(HttpStatus.INTERNAL_SERVER_ERROR, "Integridad",
                    "El documento almacenado no supera la verificación SHA-256");
        }
        return contenido;
    }

    @Transactional
    public int marcarVencidasGlobal() {
        LocalDate hoy = LocalDate.now(clock);
        List<Autorizacion> vencidas = autorizacionRepository.findVencidas(EstadoAutorizacion.ACTIVA, hoy);
        vencidas.forEach(this::vencer);
        return vencidas.size();
    }

    @Transactional(readOnly = true)
    public boolean ramaCubierta(Long proyectoId, String rama, LocalDate hoy) {
        return ramasVigentes(proyectoId, hoy).stream()
                .anyMatch(cubierta -> cubierta.getRama().equals(rama));
    }

    @Transactional(readOnly = true)
    public boolean pullRequestCubierto(Long proyectoId, String origen, String destino, LocalDate hoy) {
        Set<String> cubiertas = ramasVigentes(proyectoId, hoy).stream()
                .map(AutorizacionRama::getRama)
                .collect(java.util.stream.Collectors.toSet());
        return cubiertas.contains(origen) && cubiertas.contains(destino);
    }

    private Proyecto bloquearProyecto(Long proyectoId) {
        return proyectoRepository.findByIdForUpdate(proyectoId)
                .orElseThrow(() -> ApiException.notFound("El proyecto no existe"));
    }

    private Desarrollador desarrollador(Long usuarioId) {
        return desarrolladorRepository.findById(usuarioId)
                .orElseThrow(() -> ApiException.unauthorized("El usuario no existe"));
    }

    private List<String> normalizarRamas(List<String> ramas) {
        if (ramas == null) {
            throw ApiException.badRequest("Debe indicar al menos una rama");
        }
        Set<String> limpias = new LinkedHashSet<>();
        for (String rama : ramas) {
            if (rama == null || rama.isBlank()) {
                continue;
            }
            String limpia = rama.trim();
            if (limpia.length() > 255) {
                throw ApiException.badRequest("El nombre de rama supera 255 caracteres");
            }
            limpias.add(limpia);
        }
        if (limpias.isEmpty()) {
            throw ApiException.badRequest("Debe indicar al menos una rama");
        }
        if (limpias.size() > 100) {
            throw ApiException.badRequest("No se pueden autorizar más de 100 ramas por operación");
        }
        return List.copyOf(limpias);
    }

    private DocumentoVerificado verificarDocumento(DatosAutorizacion datos) {
        if (datos.documento() == null || datos.documento().contenido() == null
                || datos.documento().contenido().length == 0) {
            throw ApiException.badRequest("El PDF firmado es obligatorio");
        }
        byte[] contenido = datos.documento().contenido();
        if (contenido.length > properties.pdf().maxBytes()) {
            throw ApiException.payloadTooLarge("El PDF supera el tamaño máximo permitido");
        }
        String tipo = datos.documento().contentType();
        if (tipo != null && !tipo.equalsIgnoreCase("application/pdf")
                && !tipo.equalsIgnoreCase("application/octet-stream")) {
            throw ApiException.badRequest("El documento debe ser un PDF");
        }
        if (!Pdf.esPdf(contenido)) {
            throw ApiException.badRequest("El documento no tiene una firma PDF válida");
        }
        String hash = Pdf.sha256Hex(contenido);
        if (datos.hashDeclarado() != null && !datos.hashDeclarado().isBlank()
                && !datos.hashDeclarado().trim().equalsIgnoreCase(hash)) {
            throw ApiException.badRequest("El hash SHA-256 no coincide con el documento");
        }
        return new DocumentoVerificado(contenido, hash);
    }

    private void verificarSolape(Long proyectoId, List<String> ramas, LocalDate hoy) {
        Set<String> cubiertas = ramasVigentes(proyectoId, hoy).stream()
                .map(AutorizacionRama::getRama)
                .collect(java.util.stream.Collectors.toSet());
        for (String rama : ramas) {
            if (cubiertas.contains(rama)) {
                throw ApiException.conflict("La rama '" + rama + "' ya está cubierta por una autorización activa");
            }
        }
    }

    private List<AutorizacionRama> ramasVigentes(Long proyectoId, LocalDate hoy) {
        return ramaRepository.findVigentes(proyectoId, EstadoAutorizacion.ACTIVA, hoy);
    }

    private void guardarRamas(Autorizacion autorizacion, Long proyectoId, List<String> ramas) {
        for (String rama : ramas) {
            ramaRepository.save(new AutorizacionRama(autorizacion, proyectoId, rama));
        }
    }

    private void desactivarRamas(Autorizacion autorizacion) {
        List<AutorizacionRama> ramas = ramaRepository.findByAutorizacionIdOrderByRama(autorizacion.getId());
        ramas.forEach(AutorizacionRama::desactivar);
        ramaRepository.saveAll(ramas);
    }

    private void vencer(Autorizacion autorizacion) {
        autorizacion.vencer();
        desactivarRamas(autorizacion);
        publisher.publishEvent(new AutorizacionVencida(
                autorizacion.getId(), autorizacion.getProyecto().getId()));
    }

    private void vencerPendientes(Long proyectoId, LocalDate hoy) {
        autorizacionRepository.findByProyectoIdOrderByCreadoEnDesc(proyectoId).stream()
                .filter(autorizacion -> autorizacion.estaVencida(hoy))
                .forEach(this::vencer);
    }

    private AutorizacionResponse respuesta(Autorizacion autorizacion, Long usuarioId) {
        List<String> ramas = ramaRepository.findByAutorizacionIdOrderByRama(autorizacion.getId()).stream()
                .map(AutorizacionRama::getRama)
                .toList();
        boolean puedeGestionar = acceso.rol(autorizacion.getProyecto(), usuarioId) != RolProyecto.REVISOR;
        return new AutorizacionResponse(autorizacion.getId(), autorizacion.getProyecto().getId(),
                autorizacion.getEstado(), autorizacion.getFecha(), autorizacion.getFechaVencimiento(),
                autorizacion.getHashSha256(), ramas, autorizacion.getDesarrollador().getNombre(),
                puedeGestionar, autorizacion.getCreadoEn(), autorizacion.getActualizadoEn());
    }
}
