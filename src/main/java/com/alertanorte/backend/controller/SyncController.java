package com.alertanorte.backend.controller;

import com.alertanorte.backend.dto.OutboxSyncRequest;
import com.alertanorte.backend.dto.OutboxSyncResultItem;
import com.alertanorte.backend.service.OutboxSyncService;
import jakarta.validation.Valid;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/sync")
public class SyncController {

    private final OutboxSyncService outboxSyncService;

    public SyncController(OutboxSyncService outboxSyncService) {
        this.outboxSyncService = outboxSyncService;
    }

    @PostMapping("/outbox")
    public Map<String, Object> syncOutbox(
        @Valid @RequestBody OutboxSyncRequest request,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        List<OutboxSyncResultItem> results = outboxSyncService.processOutbox(request.actions(), adminToken);
        return Map.of("results", results);
    }
}
