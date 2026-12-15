package com.alertanorte.backend.dto;

import com.alertanorte.backend.model.IncidentSeverity;
import com.alertanorte.backend.model.IncidentType;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public record IncidentRequest(
    @JsonProperty("client_uuid")
    String clientUuid,

    @NotNull(message = "El tipo de incidente es obligatorio")
    IncidentType type,

    @NotNull(message = "La severidad es obligatoria")
    IncidentSeverity severity,

    @NotBlank(message = "La zona o referencia es obligatoria")
    @Size(min = 2, max = 255, message = "La zona debe tener entre 2 y 255 caracteres")
    String zone,

    @NotBlank(message = "La descripción breve es obligatoria")
    @Size(min = 4, max = 2000, message = "La descripción debe tener entre 4 y 2000 caracteres")
    String description,

    @NotNull(message = "La latitud es obligatoria")
    @DecimalMin(value = "-90.0", message = "Latitud inválida")
    @DecimalMax(value = "90.0", message = "Latitud inválida")
    Double latitude,

    @NotNull(message = "La longitud es obligatoria")
    @DecimalMin(value = "-180.0", message = "Longitud inválida")
    @DecimalMax(value = "180.0", message = "Longitud inválida")
    Double longitude,

    @JsonProperty("photo_base64")
    String photoBase64,

    @JsonProperty("created_at")
    String createdAt
) {
}
