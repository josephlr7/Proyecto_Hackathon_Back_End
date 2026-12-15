package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.Map;

public record OutboxActionRequest(
    @NotBlank(message = "action_uuid es obligatorio")
    @JsonProperty("action_uuid")
    String actionUuid,

    @NotBlank(message = "action_type es obligatorio")
    @JsonProperty("action_type")
    String actionType,

    @NotNull(message = "payload es obligatorio")
    Map<String, Object> payload
) {
}
