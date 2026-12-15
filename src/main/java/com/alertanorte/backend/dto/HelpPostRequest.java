package com.alertanorte.backend.dto;

import com.alertanorte.backend.model.HelpPostType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record HelpPostRequest(
    @JsonProperty("client_uuid")
    String clientUuid,

    @NotNull(message = "post_type es obligatorio")
    @JsonProperty("post_type")
    HelpPostType postType,

    @NotBlank(message = "La categoría es obligatoria")
    String category,

    @NotBlank(message = "El título es obligatorio")
    @Size(min = 4, max = 255, message = "El título debe tener al menos 4 caracteres")
    String title,

    @NotBlank(message = "La descripción es obligatoria")
    @Size(min = 4, max = 2000, message = "La descripción debe tener al menos 4 caracteres")
    String description,

    @NotBlank(message = "La zona o referencia es obligatoria")
    @Size(min = 2, max = 255, message = "La zona debe tener al menos 2 caracteres")
    String zone,

    @NotBlank(message = "El nombre de contacto es obligatorio")
    @Size(min = 2, max = 120, message = "El nombre de contacto debe tener al menos 2 caracteres")
    @JsonProperty("contact_name")
    String contactName,

    @NotBlank(message = "El teléfono o WhatsApp es obligatorio")
    @Size(min = 6, max = 40, message = "El teléfono o WhatsApp debe tener al menos 6 caracteres")
    @JsonProperty("contact_phone")
    String contactPhone
) {
}
