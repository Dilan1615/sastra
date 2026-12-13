package com.sastra.api.autorizaciones.eventos;

import java.time.LocalDate;

public record AutorizacionRenovada(Long autorizacionAnteriorId, Long autorizacionNuevaId,
                                   Long proyectoId, LocalDate fechaVencimiento) {
}
