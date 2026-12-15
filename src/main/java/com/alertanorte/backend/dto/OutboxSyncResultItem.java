package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record OutboxSyncResultItem(
    @JsonProperty("action_uuid") String actionUuid,
    @JsonProperty("action_type") String actionType,
    String status,
    @JsonProperty("http_status") int httpStatus,
    String message
) {
}
