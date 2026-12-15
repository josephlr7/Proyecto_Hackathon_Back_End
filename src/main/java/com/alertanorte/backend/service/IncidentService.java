package com.alertanorte.backend.service;

import com.alertanorte.backend.dto.CommentRequest;
import com.alertanorte.backend.dto.CommentResponse;
import com.alertanorte.backend.dto.IncidentRequest;
import com.alertanorte.backend.dto.IncidentResponse;
import com.alertanorte.backend.exception.ApiException;
import com.alertanorte.backend.model.*;
import com.alertanorte.backend.repository.IncidentCommentRepository;
import com.alertanorte.backend.repository.IncidentConfirmationRepository;
import com.alertanorte.backend.repository.IncidentRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
public class IncidentService {

    private static final DateTimeFormatter SQL_DATETIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");
    private static final double MERGE_RADIUS_METERS = 150.0;
    private static final long MERGE_WINDOW_HOURS = 4L;

    private final IncidentRepository incidentRepository;
    private final IncidentConfirmationRepository confirmationRepository;
    private final IncidentCommentRepository commentRepository;
    private final AdminAuthService adminAuthService;

    public IncidentService(
        IncidentRepository incidentRepository,
        IncidentConfirmationRepository confirmationRepository,
        IncidentCommentRepository commentRepository,
        AdminAuthService adminAuthService
    ) {
        this.incidentRepository = incidentRepository;
        this.confirmationRepository = confirmationRepository;
        this.commentRepository = commentRepository;
        this.adminAuthService = adminAuthService;
    }

    public record CreateResult(
        IncidentResponse item,
        boolean deduplicated,
        boolean merged,
        Long distanceMeters
    ) {}

    public record SyncResult(
        List<String> syncedUuids,
        List<IncidentResponse> items,
        int mergedCount
    ) {}

    public record CommentResult(CommentResponse item, boolean deduplicated) {}

    @Transactional(readOnly = true)
    public List<IncidentResponse> findAll(
        IncidentType type,
        IncidentSeverity severity,
        IncidentStatus status,
        boolean includeDiscarded
    ) {
        return incidentRepository.findFiltered(type, severity, status, includeDiscarded)
            .stream()
            .map(IncidentResponse::from)
            .toList();
    }

    @Transactional
    public CreateResult createOrGet(IncidentRequest req) {
        String uuid = (req.clientUuid() != null && !req.clientUuid().isBlank())
            ? req.clientUuid().trim()
            : UUID.randomUUID().toString();

        Optional<Incident> existing = incidentRepository.findByClientUuid(uuid);
        if (existing.isPresent()) {
            return new CreateResult(IncidentResponse.from(existing.get()), true, false, null);
        }

        // Si ya fue procesado como fusión de un reporte previo, devolvemos idempotencia
        Optional<IncidentConfirmation> alreadyMerged = confirmationRepository.findByClientUuid(uuid + "-merge-conf");
        if (alreadyMerged.isPresent()) {
            return new CreateResult(
                IncidentResponse.from(alreadyMerged.get().getIncident()),
                true,
                true,
                0L
            );
        }

        LocalDateTime now = LocalDateTime.now();
        Optional<NearbyMatch> nearby = findNearestActiveIncident(
            req.type(),
            req.latitude(),
            req.longitude(),
            now.minusHours(MERGE_WINDOW_HOURS)
        );

        if (nearby.isPresent()) {
            NearbyMatch match = nearby.get();
            Incident target = match.incident();
            int nextCount = target.getConfirmationsCount() + 1;
            boolean autoConfirmed = target.getStatus() == IncidentStatus.REPORTADO && nextCount >= 3;

            target.setConfirmationsCount(nextCount);
            if (autoConfirmed) {
                target.setStatus(IncidentStatus.CONFIRMADO);
            }
            if (severityRank(req.severity()) > severityRank(target.getSeverity())) {
                target.setSeverity(req.severity());
            }
            if ((target.getPhotoBase64() == null || target.getPhotoBase64().isBlank())
                && req.photoBase64() != null && !req.photoBase64().isBlank()) {
                target.setPhotoBase64(req.photoBase64());
            }
            target.setUpdatedAt(now);

            IncidentConfirmation mergeConf = new IncidentConfirmation();
            mergeConf.setIncident(target);
            mergeConf.setDeviceId("merge-" + uuid);
            mergeConf.setClientUuid(uuid + "-merge-conf");
            confirmationRepository.save(mergeConf);

            IncidentComment mergeComment = new IncidentComment();
            mergeComment.setClientUuid(uuid + "-merge-comment");
            mergeComment.setIncident(target);
            mergeComment.setAuthorName("Vecino en zona (" + req.zone().trim() + ")");
            mergeComment.setAuthorRole("CIUDADANO");
            mergeComment.setContent(req.description().trim());
            mergeComment.setCreatedAt(parseTimestampOrNow(req.createdAt()));
            commentRepository.save(mergeComment);

            Incident savedTarget = incidentRepository.save(target);
            return new CreateResult(
                IncidentResponse.from(savedTarget, autoConfirmed),
                false,
                true,
                Math.round(match.distanceMeters())
            );
        }

        Incident incident = new Incident();
        incident.setClientUuid(uuid);
        incident.setType(req.type());
        incident.setSeverity(req.severity());
        incident.setStatus(IncidentStatus.REPORTADO);
        incident.setZone(req.zone().trim());
        incident.setDescription(req.description().trim());
        incident.setLatitude(req.latitude());
        incident.setLongitude(req.longitude());
        incident.setPhotoBase64(req.photoBase64() != null && !req.photoBase64().isBlank() ? req.photoBase64() : null);
        incident.setConfirmationsCount(0);
        incident.setCreatedAt(parseTimestampOrNow(req.createdAt()));
        incident.setUpdatedAt(now);

        Incident saved = incidentRepository.save(incident);
        return new CreateResult(IncidentResponse.from(saved), false, false, null);
    }

    @Transactional
    public SyncResult syncBatch(List<IncidentRequest> reports) {
        List<String> syncedUuids = new ArrayList<>();
        List<IncidentResponse> items = new ArrayList<>();
        int mergedCount = 0;

        for (IncidentRequest req : reports) {
            CreateResult result = createOrGet(req);
            String trackedUuid = (req.clientUuid() != null && !req.clientUuid().isBlank())
                ? req.clientUuid().trim()
                : result.item().clientUuid();
            syncedUuids.add(trackedUuid);
            items.add(result.item());
            if (result.merged()) {
                mergedCount++;
            }
        }

        return new SyncResult(syncedUuids, items, mergedCount);
    }

    private record NearbyMatch(Incident incident, double distanceMeters) {}

    private Optional<NearbyMatch> findNearestActiveIncident(
        IncidentType type,
        double lat,
        double lng,
        LocalDateTime since
    ) {
        List<Incident> candidates = incidentRepository.findActiveByTypeSince(type, since);
        NearbyMatch best = null;
        for (Incident candidate : candidates) {
            double dist = haversineMeters(lat, lng, candidate.getLatitude(), candidate.getLongitude());
            if (dist <= MERGE_RADIUS_METERS && (best == null || dist < best.distanceMeters())) {
                best = new NearbyMatch(candidate, dist);
            }
        }
        return Optional.ofNullable(best);
    }

    private static double haversineMeters(double lat1, double lon1, double lat2, double lon2) {
        final double earthRadiusMeters = 6_371_000.0;
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
            + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2))
            * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));
        return earthRadiusMeters * c;
    }

    private static int severityRank(IncidentSeverity severity) {
        if (severity == null) return 0;
        return switch (severity) {
            case BAJA -> 1;
            case MEDIA -> 2;
            case CRITICA -> 3;
        };
    }

    @Transactional
    public IncidentResponse confirmIncident(Long id, String rawDeviceId, String rawClientUuid) {
        Incident incident = incidentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Incidente no encontrado"));

        String clientUuid = (rawClientUuid != null && !rawClientUuid.isBlank())
            ? rawClientUuid.trim()
            : null;

        if (clientUuid != null && confirmationRepository.findByClientUuid(clientUuid).isPresent()) {
            return IncidentResponse.from(incident, false);
        }

        String deviceId = (rawDeviceId != null && !rawDeviceId.isBlank())
            ? rawDeviceId.trim()
            : "web-client";

        if (!"web-client".equals(deviceId) && confirmationRepository.existsByIncidentIdAndDeviceId(id, deviceId)) {
            throw new ApiException(HttpStatus.CONFLICT, "Este dispositivo ya confirmó este reporte anteriormente");
        }

        int nextCount = incident.getConfirmationsCount() + 1;
        boolean autoConfirmed = incident.getStatus() == IncidentStatus.REPORTADO && nextCount >= 3;

        incident.setConfirmationsCount(nextCount);
        if (autoConfirmed) {
            incident.setStatus(IncidentStatus.CONFIRMADO);
        }
        incident.setUpdatedAt(LocalDateTime.now());

        IncidentConfirmation confirmation = new IncidentConfirmation();
        confirmation.setIncident(incident);
        confirmation.setDeviceId(deviceId);
        confirmation.setClientUuid(clientUuid);
        confirmationRepository.save(confirmation);

        Incident saved = incidentRepository.save(incident);
        return IncidentResponse.from(saved, autoConfirmed);
    }

    @Transactional
    public IncidentResponse updateStatus(Long id, String rawStatus, String adminToken) {
        adminAuthService.requireAdmin(adminToken);

        IncidentStatus nextStatus;
        try {
            nextStatus = IncidentStatus.valueOf(rawStatus.trim());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Estado de incidente inválido");
        }

        Incident incident = incidentRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Incidente no encontrado"));

        incident.setStatus(nextStatus);
        incident.setUpdatedAt(LocalDateTime.now());
        Incident saved = incidentRepository.save(incident);
        return IncidentResponse.from(saved);
    }

    @Transactional(readOnly = true)
    public List<CommentResponse> listComments(Long incidentId) {
        if (!incidentRepository.existsById(incidentId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Incidente no encontrado");
        }
        return commentRepository.findByIncidentIdOrderByCreatedAtAscIdAsc(incidentId)
            .stream()
            .map(CommentResponse::from)
            .toList();
    }

    @Transactional
    public CommentResult addComment(Long incidentId, CommentRequest req, String adminToken) {
        Incident incident = incidentRepository.findById(incidentId)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Incidente no encontrado"));

        String uuid = (req.clientUuid() != null && !req.clientUuid().isBlank())
            ? req.clientUuid().trim()
            : UUID.randomUUID().toString();

        Optional<IncidentComment> existing = commentRepository.findByClientUuid(uuid);
        if (existing.isPresent()) {
            return new CommentResult(CommentResponse.from(existing.get()), true);
        }

        boolean isAdmin = adminAuthService.isValidAdminToken(adminToken);

        IncidentComment comment = new IncidentComment();
        comment.setClientUuid(uuid);
        comment.setIncident(incident);
        comment.setAuthorName(req.authorName().trim());
        comment.setAuthorRole(isAdmin ? "AUTORIDAD" : "CIUDADANO");
        comment.setContent(req.content().trim());
        comment.setCreatedAt(parseTimestampOrNow(req.createdAt()));

        IncidentComment saved = commentRepository.save(comment);
        return new CommentResult(CommentResponse.from(saved), false);
    }

    private LocalDateTime parseTimestampOrNow(String raw) {
        if (raw == null || raw.isBlank()) {
            return LocalDateTime.now();
        }
        String trimmed = raw.trim();
        try {
            return LocalDateTime.parse(trimmed, SQL_DATETIME);
        } catch (Exception ignored) {
            try {
                return LocalDateTime.parse(trimmed);
            } catch (Exception ignoredAgain) {
                return LocalDateTime.now();
            }
        }
    }
}
