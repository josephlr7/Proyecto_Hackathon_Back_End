package com.alertanorte.backend.dto;

import com.alertanorte.backend.model.Incident;
import com.alertanorte.backend.model.IncidentSeverity;
import com.alertanorte.backend.model.IncidentStatus;
import com.alertanorte.backend.model.IncidentType;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

@JsonInclude(JsonInclude.Include.NON_NULL)
public record IncidentResponse(
    Long id,
    @JsonProperty("client_uuid") String clientUuid,
    IncidentType type,
    IncidentSeverity severity,
    IncidentStatus status,
    String zone,
    String description,
    Double latitude,
    Double longitude,
    @JsonProperty("photo_base64") String photoBase64,
    @JsonProperty("confirmations_count") Integer confirmationsCount,
    @JsonProperty("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt,
    @JsonProperty("updated_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime updatedAt,
    @JsonProperty("auto_confirmed") Boolean autoConfirmed
) {
    public static IncidentResponse from(Incident incident) {
        return from(incident, null);
    }

    public static IncidentResponse from(Incident incident, Boolean autoConfirmed) {
        return new IncidentResponse(
            incident.getId(),
            incident.getClientUuid(),
            incident.getType(),
            incident.getSeverity(),
            incident.getStatus(),
            incident.getZone(),
            incident.getDescription(),
            incident.getLatitude(),
            incident.getLongitude(),
            incident.getPhotoBase64(),
            incident.getConfirmationsCount(),
            incident.getCreatedAt(),
            incident.getUpdatedAt(),
            autoConfirmed
        );
    }
}
