package com.alertanorte.backend.service;

import com.alertanorte.backend.dto.ClaimHelpPostRequest;
import com.alertanorte.backend.dto.HelpPostRequest;
import com.alertanorte.backend.dto.HelpPostResponse;
import com.alertanorte.backend.exception.ApiException;
import com.alertanorte.backend.model.HelpPost;
import com.alertanorte.backend.model.HelpPostStatus;
import com.alertanorte.backend.model.HelpPostType;
import com.alertanorte.backend.repository.HelpPostRepository;
import org.springframework.dao.OptimisticLockingFailureException;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

@Service
public class HelpPostService {

    private static final Map<HelpPostType, Set<String>> CATEGORIES_BY_TYPE = Map.of(
        HelpPostType.DEMANDA, Set.of("AGUA", "VIVERES", "ABRIGO", "EVACUACION", "RESCATE"),
        HelpPostType.OFERTA, Set.of("TRANSPORTE", "ACOPIO", "VOLUNTARIOS", "INSUMOS")
    );

    private final HelpPostRepository helpPostRepository;
    private final AdminAuthService adminAuthService;

    public HelpPostService(HelpPostRepository helpPostRepository, AdminAuthService adminAuthService) {
        this.helpPostRepository = helpPostRepository;
        this.adminAuthService = adminAuthService;
    }

    public record CreateResult(HelpPostResponse item, boolean deduplicated) {}

    @Transactional(readOnly = true)
    public List<HelpPostResponse> findAll(HelpPostType postType, HelpPostStatus status, String category) {
        String cleanCategory = (category != null && !category.isBlank()) ? category.trim() : null;
        return helpPostRepository.findFiltered(postType, status, cleanCategory)
            .stream()
            .map(HelpPostResponse::from)
            .toList();
    }

    @Transactional
    public CreateResult createOrGet(HelpPostRequest req) {
        String uuid = (req.clientUuid() != null && !req.clientUuid().isBlank())
            ? req.clientUuid().trim()
            : UUID.randomUUID().toString();

        Optional<HelpPost> existing = helpPostRepository.findByClientUuid(uuid);
        if (existing.isPresent()) {
            return new CreateResult(HelpPostResponse.from(existing.get()), true);
        }

        String normalizedCategory = req.category().trim().toUpperCase();
        Set<String> allowed = CATEGORIES_BY_TYPE.get(req.postType());
        if (allowed == null || !allowed.contains(normalizedCategory)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Categoría inválida para " + req.postType());
        }

        HelpPost post = new HelpPost();
        post.setClientUuid(uuid);
        post.setPostType(req.postType());
        post.setCategory(normalizedCategory);
        post.setTitle(req.title().trim());
        post.setDescription(req.description().trim());
        post.setZone(req.zone().trim());
        post.setContactName(req.contactName().trim());
        post.setContactPhone(req.contactPhone().trim());
        post.setStatus(HelpPostStatus.ABIERTO);
        LocalDateTime now = LocalDateTime.now();
        post.setCreatedAt(now);
        post.setUpdatedAt(now);

        HelpPost saved = helpPostRepository.save(post);
        return new CreateResult(HelpPostResponse.from(saved), false);
    }

    @Transactional
    public HelpPostResponse claim(Long id, ClaimHelpPostRequest req) {
        HelpPost post = helpPostRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Publicación de ayuda no encontrada"));

        if (post.getStatus() != HelpPostStatus.ABIERTO) {
            String owner = (post.getClaimedBy() != null && !post.getClaimedBy().isBlank())
                ? post.getClaimedBy()
                : "otro voluntario";
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Este caso ya está en estado " + post.getStatus() + " (tomado por " + owner + ")."
            );
        }

        post.setStatus(HelpPostStatus.EN_COORDINACION);
        post.setClaimedBy(req.volunteerName().trim() + " (" + req.volunteerPhone().trim() + ")");
        post.setUpdatedAt(LocalDateTime.now());

        try {
            HelpPost saved = helpPostRepository.saveAndFlush(post);
            return HelpPostResponse.from(saved);
        } catch (OptimisticLockingFailureException ex) {
            throw new ApiException(
                HttpStatus.CONFLICT,
                "Otro voluntario acaba de tomar este pedido simultáneamente."
            );
        }
    }

    @Transactional
    public HelpPostResponse updateStatus(Long id, String rawStatus, String adminToken) {
        adminAuthService.requireAdmin(adminToken);

        HelpPostStatus nextStatus;
        try {
            nextStatus = HelpPostStatus.valueOf(rawStatus.trim());
        } catch (IllegalArgumentException ex) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Estado de publicación inválido");
        }

        HelpPost post = helpPostRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Publicación de ayuda no encontrada"));

        post.setStatus(nextStatus);
        post.setUpdatedAt(LocalDateTime.now());
        HelpPost saved = helpPostRepository.save(post);
        return HelpPostResponse.from(saved);
    }

    @Transactional
    public void deletePost(Long id, String adminToken) {
        adminAuthService.requireAdmin(adminToken);
        if (!helpPostRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Publicación de ayuda no encontrada");
        }
        helpPostRepository.deleteById(id);
    }
}
