package com.sastra.api.autorizaciones;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;

public record AutorizacionResponse(Long id, Long proyectoId, EstadoAutorizacion estado,
                                   LocalDate fecha, LocalDate fechaVencimiento, String hashSha256,
                                   List<String> ramas, String registradaPor, boolean puedeGestionar,
                                   Instant creadoEn, Instant actualizadoEn) {
}
