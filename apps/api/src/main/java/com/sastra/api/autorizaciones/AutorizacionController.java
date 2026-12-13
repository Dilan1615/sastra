package com.sastra.api.autorizaciones;

import com.sastra.api.error.ApiException;
import com.sastra.api.security.UsuarioActual;
import java.io.IOException;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/proyectos/{proyectoId}/autorizaciones")
public class AutorizacionController {

    private final AutorizacionService autorizacionService;

    public AutorizacionController(AutorizacionService autorizacionService) {
        this.autorizacionService = autorizacionService;
    }

    @GetMapping
    public List<AutorizacionResponse> listar(@PathVariable Long proyectoId,
                                             Authentication authentication) {
        return autorizacionService.listar(proyectoId, UsuarioActual.id(authentication));
    }

    @GetMapping("/{autorizacionId}")
    public AutorizacionResponse obtener(@PathVariable Long proyectoId,
                                        @PathVariable Long autorizacionId,
                                        Authentication authentication) {
        return autorizacionService.obtener(proyectoId, autorizacionId, UsuarioActual.id(authentication));
    }

    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @ResponseStatus(HttpStatus.CREATED)
    public AutorizacionResponse registrar(
            @PathVariable Long proyectoId,
            @RequestParam("pdf") MultipartFile pdf,
            @RequestParam(value = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam("ramas") List<String> ramas,
            @RequestParam(value = "hashSha256", required = false) String hashSha256,
            Authentication authentication) {
        DatosAutorizacion datos = new DatosAutorizacion(documento(pdf), fecha, ramas, hashSha256);
        return autorizacionService.registrar(proyectoId, UsuarioActual.id(authentication), datos);
    }

    @PostMapping(value = "/{autorizacionId}/renovar", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public AutorizacionResponse renovar(
            @PathVariable Long proyectoId,
            @PathVariable Long autorizacionId,
            @RequestParam("pdf") MultipartFile pdf,
            @RequestParam(value = "fecha", required = false)
            @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate fecha,
            @RequestParam("ramas") List<String> ramas,
            @RequestParam(value = "hashSha256", required = false) String hashSha256,
            Authentication authentication) {
        DatosAutorizacion datos = new DatosAutorizacion(documento(pdf), fecha, ramas, hashSha256);
        return autorizacionService.renovar(proyectoId, autorizacionId,
                UsuarioActual.id(authentication), datos);
    }

    @PostMapping("/{autorizacionId}/revocar")
    public AutorizacionResponse revocar(@PathVariable Long proyectoId,
                                        @PathVariable Long autorizacionId,
                                        Authentication authentication) {
        return autorizacionService.revocar(proyectoId, autorizacionId,
                UsuarioActual.id(authentication));
    }

    @GetMapping("/{autorizacionId}/documento")
    public ResponseEntity<byte[]> documento(@PathVariable Long proyectoId,
                                            @PathVariable Long autorizacionId,
                                            Authentication authentication) {
        byte[] contenido = autorizacionService.documento(
                proyectoId, autorizacionId, UsuarioActual.id(authentication));
        return ResponseEntity.ok()
                .contentType(MediaType.APPLICATION_PDF)
                .header(HttpHeaders.CONTENT_DISPOSITION, ContentDisposition.attachment()
                        .filename("autorizacion-" + autorizacionId + ".pdf")
                        .build().toString())
                .body(contenido);
    }

    private DocumentoPdf documento(MultipartFile pdf) {
        try {
            return new DocumentoPdf(pdf.getBytes(), pdf.getOriginalFilename(), pdf.getContentType());
        } catch (IOException exception) {
            throw ApiException.badRequest("No se pudo leer el documento adjunto");
        }
    }
}
