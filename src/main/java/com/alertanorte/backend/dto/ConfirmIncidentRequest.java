package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public record ConfirmIncidentRequest(
    @JsonProperty("device_id")
    String deviceId,

    @JsonProperty("client_uuid")
    String clientUuid
) {
}
