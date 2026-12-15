package com.alertanorte.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record IncidentSyncRequest(
    @NotNull(message = "Se esperaba un arreglo 'reports'")
    @Valid
    List<IncidentRequest> reports
) {
}
