package com.alertanorte.backend.controller;

import com.alertanorte.backend.dto.MedicineOrderRequest;
import com.alertanorte.backend.dto.MedicineResourceRequest;
import com.alertanorte.backend.model.MedicineOrder;
import com.alertanorte.backend.model.MedicineResource;
import com.alertanorte.backend.service.HealthResourceService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/health-resources")
public class HealthResourceController {

    private static final String MEDICAL_DISCLAIMER =
        "Información referencial basada en datos abiertos MINSA/DIGEMID. No reemplaza la evaluación ni receta médica. Ante fiebre alta, sangrado o signos de alarma, acude a un establecimiento de salud o llama al 106 (SAMU) / 113 (MINSA).";

    private final HealthResourceService healthResourceService;

    public HealthResourceController(HealthResourceService healthResourceService) {
        this.healthResourceService = healthResourceService;
    }

    @GetMapping
    public Map<String, Object> search(
        @RequestParam(required = false) String q,
        @RequestParam(required = false) String category,
        @RequestParam(required = false) String district
    ) {
        return Map.of(
            "items", healthResourceService.search(q, category, district),
            "disclaimer", MEDICAL_DISCLAIMER
        );
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> create(
        @Valid @RequestBody MedicineResourceRequest request,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        MedicineResource created = healthResourceService.create(request, adminToken);
        return ResponseEntity.status(HttpStatus.CREATED).body(Map.of("item", created));
    }

    @PutMapping("/{id}")
    public Map<String, Object> update(
        @PathVariable Long id,
        @Valid @RequestBody MedicineResourceRequest request,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        MedicineResource updated = healthResourceService.update(id, request, adminToken);
        return Map.of("item", updated);
    }

    @DeleteMapping("/{id}")
    public Map<String, Object> delete(
        @PathVariable Long id,
        @RequestHeader(value = "X-Admin-Token", required = false) String adminToken
    ) {
        healthResourceService.delete(id, adminToken);
        return Map.of("deleted", true, "id", id);
    }

    @GetMapping("/orders")
    public Map<String, Object> listOrders() {
        return Map.of("items", healthResourceService.listOrders());
    }

    @PostMapping("/orders")
    public ResponseEntity<Map<String, Object>> createOrder(@Valid @RequestBody MedicineOrderRequest request) {
        MedicineOrder created = healthResourceService.createOrder(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(
            Map.of(
                "item", created,
                "disclaimer", MEDICAL_DISCLAIMER
            )
        );
    }
}
