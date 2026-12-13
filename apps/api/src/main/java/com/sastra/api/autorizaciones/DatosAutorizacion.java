package com.sastra.api.autorizaciones;

import java.time.LocalDate;
import java.util.List;

public record DatosAutorizacion(DocumentoPdf documento, LocalDate fecha, List<String> ramas,
                                String hashDeclarado) {
}
