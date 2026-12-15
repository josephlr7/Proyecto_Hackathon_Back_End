package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import java.util.List;
import java.util.Map;

public record AiChatResponse(
    String reply,
    @JsonProperty("suggested_actions") List<String> suggestedActions,
    @JsonProperty("emergency_numbers") List<Map<String, String>> emergencyNumbers,
    String provider,
    String disclaimer
) {
}
