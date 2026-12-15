package com.alertanorte.backend.dto;

import com.alertanorte.backend.model.IncidentSeverity;
import com.alertanorte.backend.model.IncidentType;
import com.fasterxml.jackson.annotation.JsonProperty;

public record AiTriageResponse(
    @JsonProperty("suggested_type") IncidentType suggestedType,
    @JsonProperty("suggested_severity") IncidentSeverity suggestedSeverity,
    String reasoning,
    String provider
) {
}
