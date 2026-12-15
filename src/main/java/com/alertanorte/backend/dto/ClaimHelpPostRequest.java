package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ClaimHelpPostRequest(
    @NotBlank(message = "Indica tu nombre para coordinar la ayuda")
    @Size(min = 2, max = 100)
    @JsonProperty("volunteer_name")
    String volunteerName,

    @NotBlank(message = "Indica un teléfono de contacto")
    @Size(min = 6, max = 40)
    @JsonProperty("volunteer_phone")
    String volunteerPhone,

    @JsonProperty("action_uuid")
    String actionUuid
) {
}
