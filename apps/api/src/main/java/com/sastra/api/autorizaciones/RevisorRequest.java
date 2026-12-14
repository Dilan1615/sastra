package com.sastra.api.autorizaciones;

import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record RevisorRequest(
        @NotBlank(message = "El correo es obligatorio")
        @Email(message = "Correo inválido")
        @Size(max = 180, message = "El correo no puede superar 180 caracteres")
        String correo) {
}
