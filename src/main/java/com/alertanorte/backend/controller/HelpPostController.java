package com.alertanorte.backend.controller;

import com.alertanorte.backend.dto.ClaimHelpPostRequest;
import com.alertanorte.backend.dto.HelpPostRequest;
import com.alertanorte.backend.dto.HelpPostResponse;
import com.alertanorte.backend.dto.StatusUpdateRequest;
import com.alertanorte.backend.model.HelpPostStatus;
import com.alertanorte.backend.model.HelpPostType;
import com.alertanorte.backend.service.HelpPostService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/help-posts")
public class HelpPostController {

    private final HelpPostService helpPostService;

    public HelpPostController(HelpPostService helpPostService) {
        this.helpPostService = helpPostService;
    }

    @GetMapping
    public Map<String, Object> list(
        @RequestParam(name = "post_type", required = false) HelpPostType postType,
        @RequestParam(required = false) HelpPostStatus status,
        @RequestParam(required = false) String category
    ) {
        return Map.of("items", helpPostService.findAll(postType, status, category));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(@Valid @RequestBody HelpPostRequest request) {
        HelpPostService.CreateResult result = helpPostService.createOrGet(request);
        HttpStatus status = result.deduplicated() ? HttpStatus.OK : HttpStatus.CREATED;
        return ResponseEntity.status(status).body(
            Map.of(
                "item", result.item(),
                "deduplicated", result.deduplicated()
            )
        );
    }

    @PostMapping("/{id}/claim")
    public Map<String, Object> claim(
        @PathVariable Long id,
        @Valid @RequestBody ClaimHelpPostRequest request
    ) {
        HelpPostResponse updated = helpPostService.claim(id, request);
        return Map.of("item", updated);
    }

    @PatchMapping("/{id}/status")
    public Map<String, Object> updateStatus(
        @PathVariable Long id,
        @Valid @RequestBody StatusUpdateRequest request,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        HelpPostResponse updated = helpPostService.updateStatus(id, request.status(), adminToken);
        return Map.of("item", updated);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(
        @PathVariable Long id,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        helpPostService.deletePost(id, adminToken);
        return Map.of("deleted", true, "id", id);
    }
}
