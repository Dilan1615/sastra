package com.sastra.api.autorizaciones.eventos;

import java.time.LocalDate;

public record AutorizacionRegistrada(Long autorizacionId, Long proyectoId, LocalDate fechaVencimiento) {
}
