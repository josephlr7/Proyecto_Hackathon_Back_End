package com.alertanorte.backend.service;

import com.alertanorte.backend.dto.MedicineOrderRequest;
import com.alertanorte.backend.dto.MedicineResourceRequest;
import com.alertanorte.backend.exception.ApiException;
import com.alertanorte.backend.model.MedicineOrder;
import com.alertanorte.backend.model.MedicineResource;
import com.alertanorte.backend.repository.MedicineOrderRepository;
import com.alertanorte.backend.repository.MedicineResourceRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.UUID;

@Service
public class HealthResourceService {

    private static final Set<String> VALID_CATEGORIES = Set.of(
        "HIDRATACION", "DENGUE_PREVENCION", "BOTIQUIN", "AGUA_SEGURA", "ANTIBIOTICO_RECETA"
    );
    private static final Set<String> VALID_STOCK_STATUSES = Set.of(
        "DISPONIBLE", "STOCK_BAJO", "AGOTADO"
    );

    private final MedicineResourceRepository medicineRepository;
    private final MedicineOrderRepository orderRepository;
    private final AdminAuthService adminAuthService;

    public HealthResourceService(
        MedicineResourceRepository medicineRepository,
        MedicineOrderRepository orderRepository,
        AdminAuthService adminAuthService
    ) {
        this.medicineRepository = medicineRepository;
        this.orderRepository = orderRepository;
        this.adminAuthService = adminAuthService;
    }

    @Transactional(readOnly = true)
    public List<MedicineResource> search(String q, String category, String district) {
        String cleanQ = (q != null && !q.isBlank()) ? q.trim().toLowerCase(Locale.ROOT) : null;
        String cleanCategory = (category != null && !category.isBlank()) ? category.trim().toUpperCase(Locale.ROOT) : null;
        String cleanDistrict = (district != null && !district.isBlank()) ? district.trim().toLowerCase(Locale.ROOT) : null;

        return medicineRepository.findAllByOrderByReferencePricePenAscIdAsc().stream()
            .filter(item -> cleanCategory == null || cleanCategory.equalsIgnoreCase(item.getCategory()))
            .filter(item -> cleanDistrict == null || containsIgnoreCase(item.getDistrict(), cleanDistrict))
            .filter(item -> cleanQ == null
                || containsIgnoreCase(item.getName(), cleanQ)
                || containsIgnoreCase(item.getPharmacyName(), cleanQ))
            .toList();
    }

    private static boolean containsIgnoreCase(String value, String lowerNeedle) {
        return value != null && value.toLowerCase(Locale.ROOT).contains(lowerNeedle);
    }

    @Transactional
    public MedicineResource create(MedicineResourceRequest req, String adminToken) {
        adminAuthService.requireAdmin(adminToken);
        MedicineResource entity = new MedicineResource();
        applyRequest(entity, req);
        return medicineRepository.save(entity);
    }

    @Transactional
    public MedicineResource update(Long id, MedicineResourceRequest req, String adminToken) {
        adminAuthService.requireAdmin(adminToken);
        MedicineResource entity = medicineRepository.findById(id)
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Insumo o medicamento no encontrado"));
        applyRequest(entity, req);
        return medicineRepository.save(entity);
    }

    @Transactional
    public void delete(Long id, String adminToken) {
        adminAuthService.requireAdmin(adminToken);
        if (!medicineRepository.existsById(id)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Insumo o medicamento no encontrado");
        }
        medicineRepository.deleteById(id);
    }

    private void applyRequest(MedicineResource entity, MedicineResourceRequest req) {
        String category = req.category().trim().toUpperCase();
        if (!VALID_CATEGORIES.contains(category)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Categoría de salud inválida");
        }
        String stock = req.stockStatus().trim().toUpperCase();
        if (!VALID_STOCK_STATUSES.contains(stock)) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Estado de stock inválido");
        }

        entity.setName(req.name().trim());
        entity.setCategory(category);
        entity.setPharmacyName(req.pharmacyName().trim());
        entity.setDistrict(req.district().trim());
        entity.setAddress(req.address().trim());
        entity.setReferencePricePen(req.referencePricePen());
        entity.setStockStatus(stock);
        entity.setRequiresPrescription(Boolean.TRUE.equals(req.requiresPrescription()));
        entity.setDeliveryAvailable(Boolean.TRUE.equals(req.deliveryAvailable()));
        entity.setContactPhone(req.contactPhone().trim());
        entity.setSourceCitation(
            (req.sourceCitation() != null && !req.sourceCitation().isBlank())
                ? req.sourceCitation().trim()
                : "Observatorio DIGEMID / MINSA (Actualizado por Autoridad)"
        );
    }

    @Transactional(readOnly = true)
    public List<MedicineOrder> listOrders() {
        return orderRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional
    public MedicineOrder createOrder(MedicineOrderRequest req) {
        MedicineResource resource = medicineRepository.findById(req.medicineId())
            .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Medicamento o insumo no encontrado"));

        if ("AGOTADO".equalsIgnoreCase(resource.getStockStatus())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Este producto figura agotado en el punto seleccionado");
        }

        MedicineOrder order = new MedicineOrder();
        order.setTrackingCode("PED-" + UUID.randomUUID().toString().substring(0, 6).toUpperCase());
        order.setMedicineId(resource.getId());
        order.setMedicineName(resource.getName() + " (" + resource.getPharmacyName() + ")");
        order.setQuantity(req.quantity());
        order.setRequesterName(req.requesterName().trim());
        order.setRequesterPhone(req.requesterPhone().trim());
        order.setDeliveryAddress(req.deliveryAddress().trim());
        order.setStatus("SOLICITADO");

        return orderRepository.save(order);
    }
}
