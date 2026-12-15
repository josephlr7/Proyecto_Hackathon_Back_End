package com.alertanorte.backend.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotNull;
import java.util.List;

public record OutboxSyncRequest(
    @NotNull(message = "Se esperaba un arreglo 'actions'")
    @Valid
    List<OutboxActionRequest> actions
) {
}
