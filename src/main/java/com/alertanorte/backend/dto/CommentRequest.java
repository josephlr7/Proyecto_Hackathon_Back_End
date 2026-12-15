package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CommentRequest(
    @JsonProperty("client_uuid")
    String clientUuid,

    @NotBlank(message = "Indica tu nombre o referencia vecinal")
    @Size(min = 2, max = 100)
    @JsonProperty("author_name")
    String authorName,

    @NotBlank(message = "El comentario no puede estar vacío")
    @Size(min = 2, max = 1000)
    String content,

    @JsonProperty("created_at")
    String createdAt
) {
}
