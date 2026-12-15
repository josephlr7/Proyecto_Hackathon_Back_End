package com.alertanorte.backend.controller;

import com.alertanorte.backend.dto.AiChatRequest;
import com.alertanorte.backend.dto.AiChatResponse;
import com.alertanorte.backend.dto.AiTriageRequest;
import com.alertanorte.backend.dto.AiTriageResponse;
import com.alertanorte.backend.service.AiAssistantService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/ai")
public class AiController {

    private final AiAssistantService aiAssistantService;

    public AiController(AiAssistantService aiAssistantService) {
        this.aiAssistantService = aiAssistantService;
    }

    @PostMapping("/chat")
    public AiChatResponse chat(@Valid @RequestBody AiChatRequest request) {
        return aiAssistantService.chat(request.message(), request.district());
    }

    @PostMapping("/triage")
    public AiTriageResponse triage(@Valid @RequestBody AiTriageRequest request) {
        return aiAssistantService.triageIncident(request.description(), request.zone());
    }
}
