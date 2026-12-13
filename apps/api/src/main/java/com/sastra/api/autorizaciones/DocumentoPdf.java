package com.sastra.api.autorizaciones;

public record DocumentoPdf(byte[] contenido, String nombreArchivo, String contentType) {
}
