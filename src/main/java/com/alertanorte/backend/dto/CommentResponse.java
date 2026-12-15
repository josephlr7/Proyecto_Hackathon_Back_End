package com.alertanorte.backend.dto;

import com.alertanorte.backend.model.IncidentComment;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record CommentResponse(
    Long id,
    @JsonProperty("client_uuid") String clientUuid,
    @JsonProperty("incident_id") Long incidentId,
    @JsonProperty("author_name") String authorName,
    @JsonProperty("author_role") String authorRole,
    String content,
    @JsonProperty("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt
) {
    public static CommentResponse from(IncidentComment c) {
        return new CommentResponse(
            c.getId(),
            c.getClientUuid(),
            c.getIncident().getId(),
            c.getAuthorName(),
            c.getAuthorRole(),
            c.getContent(),
            c.getCreatedAt()
        );
    }
}
