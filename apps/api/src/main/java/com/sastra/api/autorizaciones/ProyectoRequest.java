package com.sastra.api.autorizaciones;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;

public record ProyectoRequest(
        @NotBlank(message = "El nombre es obligatorio")
        @Size(max = 160, message = "El nombre no puede superar 160 caracteres")
        String nombre,
        @NotBlank(message = "La URL del repositorio es obligatoria")
        @Size(max = 500, message = "La URL no puede superar 500 caracteres")
        @Pattern(regexp = "^https?://\\S+$", message = "La URL debe comenzar con http:// o https://")
        String urlRepositorio,
        @NotBlank(message = "La tecnología es obligatoria")
        @Size(max = 80, message = "La tecnología no puede superar 80 caracteres")
        String tecnologia) {
}
