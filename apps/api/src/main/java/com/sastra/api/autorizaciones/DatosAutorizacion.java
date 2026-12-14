package com.sastra.api.autorizaciones;

import java.util.List;

public record DatosAutorizacion(DocumentoPdf documento, List<String> ramas) {
}
