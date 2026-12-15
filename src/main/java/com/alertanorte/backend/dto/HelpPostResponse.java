package com.alertanorte.backend.dto;

import com.alertanorte.backend.model.HelpPost;
import com.alertanorte.backend.model.HelpPostStatus;
import com.alertanorte.backend.model.HelpPostType;
import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDateTime;

public record HelpPostResponse(
    Long id,
    @JsonProperty("client_uuid") String clientUuid,
    @JsonProperty("post_type") HelpPostType postType,
    String category,
    String title,
    String description,
    String zone,
    @JsonProperty("contact_name") String contactName,
    @JsonProperty("contact_phone") String contactPhone,
    HelpPostStatus status,
    @JsonProperty("claimed_by") String claimedBy,
    Long version,
    @JsonProperty("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime createdAt,
    @JsonProperty("updated_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    LocalDateTime updatedAt
) {
    public static HelpPostResponse from(HelpPost post) {
        return new HelpPostResponse(
            post.getId(),
            post.getClientUuid(),
            post.getPostType(),
            post.getCategory(),
            post.getTitle(),
            post.getDescription(),
            post.getZone(),
            post.getContactName(),
            post.getContactPhone(),
            post.getStatus(),
            post.getClaimedBy(),
            post.getVersion(),
            post.getCreatedAt(),
            post.getUpdatedAt()
        );
    }
}
