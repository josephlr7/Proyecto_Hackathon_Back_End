package com.alertanorte.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiChatRequest(
    @NotBlank(message = "Escribe tu consulta para el asistente")
    @Size(min = 2, max = 1000)
    String message,

    String district
) {
}
