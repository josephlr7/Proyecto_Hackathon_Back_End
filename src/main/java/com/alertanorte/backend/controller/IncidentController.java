package com.alertanorte.backend.controller;

import com.alertanorte.backend.dto.*;
import com.alertanorte.backend.model.IncidentSeverity;
import com.alertanorte.backend.model.IncidentStatus;
import com.alertanorte.backend.model.IncidentType;
import com.alertanorte.backend.service.AdminAuthService;
import com.alertanorte.backend.service.IncidentService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/incidents")
public class IncidentController {

    private final IncidentService incidentService;
    private final AdminAuthService adminAuthService;

    public IncidentController(IncidentService incidentService, AdminAuthService adminAuthService) {
        this.incidentService = incidentService;
        this.adminAuthService = adminAuthService;
    }

    @GetMapping
    public Map<String, Object> list(
        @RequestParam(required = false) IncidentType type,
        @RequestParam(required = false) IncidentSeverity severity,
        @RequestParam(required = false) IncidentStatus status,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        boolean includeDiscarded = adminAuthService.isValidAdminToken(adminToken);
        return Map.of("items", incidentService.findAll(type, severity, status, includeDiscarded));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody IncidentRequest request) {
        IncidentService.CreateResult result = incidentService.createOrGet(request);
        HttpStatus status = (result.deduplicated() || result.merged()) ? HttpStatus.OK : HttpStatus.CREATED;
        Map<String, Object> body = new java.util.LinkedHashMap<>();
        body.put("item", result.item());
        body.put("deduplicated", result.deduplicated());
        body.put("merged", result.merged());
        if (result.distanceMeters() != null) {
            body.put("distance_meters", result.distanceMeters());
        }
        return ResponseEntity.status(status).body(body);
    }

    @PostMapping("/sync")
    public Map<String, Object> sync(@Valid @RequestBody IncidentSyncRequest request) {
        IncidentService.SyncResult result = incidentService.syncBatch(request.reports());
        return Map.of(
            "synced_uuids", result.syncedUuids(),
            "items", result.items(),
            "merged_count", result.mergedCount()
        );
    }

    @PostMapping("/{id}/confirm")
    public Map<String, Object> confirm(
        @PathVariable Long id,
        @RequestBody(required = false) ConfirmIncidentRequest request
    ) {
        String deviceId = request != null ? request.deviceId() : null;
        String clientUuid = request != null ? request.clientUuid() : null;
        IncidentResponse updated = incidentService.confirmIncident(id, deviceId, clientUuid);
        return Map.of("item", updated);
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody StatusUpdateRequest request,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        IncidentResponse updated = incidentService.updateStatus(id, request.status(), adminToken);
        return Map.of("item", updated);
    }

    @GetMapping("/{id}/comments")
    public Map<String, Object> listComments(@PathVariable Long id) {
        return Map.of("items", incidentService.listComments(id));
    }

    @PostMapping("/{id}/comments")
    public ResponseEntity<Map<String, Object>> addComment(
        @PathVariable Long id,
        @Valid @RequestBody CommentRequest request,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        IncidentService.CommentResult result = incidentService.addComment(id, request, adminToken);
        HttpStatus status = result.deduplicated() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(
            Map.of(
                "item", result.item(),
                "deduplicated", result.deduplicated()
            )
        );
    }
}
