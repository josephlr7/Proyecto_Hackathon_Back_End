package com.alertanorte.backend.dto;

import jakarta.validation.constraints.NotBlank;

public record AdminLoginRequest(
    @NotBlank(message = "Ingresa el PIN institucional")
    String pin
) {
}
