package com.alertanorte.backend.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record AiTriageRequest(
    @NotBlank(message = "Describe brevemente el evento para analizarlo")
    @Size(min = 4, max = 2000)
    String description,

    String zone
) {
}
