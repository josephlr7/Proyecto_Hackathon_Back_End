package com.alertanorte.backend.service;

import com.alertanorte.backend.dto.*;
import com.alertanorte.backend.exception.ApiException;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

@Service
public class OutboxSyncService {

    private final IncidentService incidentService;
    private final HelpPostService helpPostService;
    private final ObjectMapper objectMapper;

    public OutboxSyncService(
        IncidentService incidentService,
        HelpPostService helpPostService,
        ObjectMapper objectMapper
    ) {
        this.incidentService = incidentService;
        this.helpPostService = helpPostService;
        this.objectMapper = objectMapper;
    }

    public List<OutboxSyncResultItem> processOutbox(List<OutboxActionRequest> actions, String adminToken) {
        List<OutboxSyncResultItem> results = new ArrayList<>();

        for (OutboxActionRequest action : actions) {
            try {
                String msg = executeSingle(action, adminToken);
                results.add(new OutboxSyncResultItem(
                    action.actionUuid(),
                    action.actionType(),
                    "SYNCED",
                    200,
                    msg
                ));
            } catch (ApiException ex) {
                String statusLabel = ex.getStatus() == HttpStatus.CONFLICT ? "CONFLICT" : "ERROR";
                results.add(new OutboxSyncResultItem(
                    action.actionUuid(),
                    action.actionType(),
                    statusLabel,
                    ex.getStatus().value(),
                    ex.getMessage()
                ));
            } catch (Exception ex) {
                results.add(new OutboxSyncResultItem(
                    action.actionUuid(),
                    action.actionType(),
                    "ERROR",
                    400,
                    "No se pudo procesar la acción offline: " + ex.getMessage()
                ));
            }
        }

        return results;
    }

    private String executeSingle(OutboxActionRequest action, String adminToken) {
        Map<String, Object> payload = action.payload();
        return switch (action.actionType()) {
            case "CONFIRM_INCIDENT" -> {
                Long incidentId = asLong(payload.get("incident_id"));
                String deviceId = asString(payload.get("device_id"));
                incidentService.confirmIncident(incidentId, deviceId, action.actionUuid());
                yield "Confirmación vecinal sincronizada";
            }
            case "CREATE_COMMENT" -> {
                Long incidentId = asLong(payload.get("incident_id"));
                CommentRequest req = new CommentRequest(
                    action.actionUuid(),
                    asString(payload.get("author_name")),
                    asString(payload.get("content")),
                    asString(payload.get("created_at"))
                );
                incidentService.addComment(incidentId, req, adminToken);
                yield "Comentario sincronizado";
            }
            case "CREATE_HELP_POST" -> {
                HelpPostRequest req = objectMapper.convertValue(payload, HelpPostRequest.class);
                HelpPostRequest withUuid = new HelpPostRequest(
                    action.actionUuid(),
                    req.postType(),
                    req.category(),
                    req.title(),
                    req.description(),
                    req.zone(),
                    req.contactName(),
                    req.contactPhone()
                );
                helpPostService.createOrGet(withUuid);
                yield "Publicación de ayuda sincronizada";
            }
            case "CLAIM_HELP_POST" -> {
                Long postId = asLong(payload.get("post_id"));
                ClaimHelpPostRequest req = new ClaimHelpPostRequest(
                    asString(payload.get("volunteer_name")),
                    asString(payload.get("volunteer_phone")),
                    action.actionUuid()
                );
                helpPostService.claim(postId, req);
                yield "Coordinación de ayuda confirmada";
            }
            default -> throw new ApiException(HttpStatus.BAD_REQUEST, "Tipo de acción desconocido: " + action.actionType());
        };
    }

    private Long asLong(Object val) {
        if (val instanceof Number n) return n.longValue();
        if (val != null) return Long.parseLong(String.valueOf(val));
        throw new ApiException(HttpStatus.BAD_REQUEST, "Falta el identificador objetivo en payload");
    }

    private String asString(Object val) {
        return val == null ? "" : String.valueOf(val);
    }
}
