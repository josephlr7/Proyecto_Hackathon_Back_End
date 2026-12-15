package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.*;

public record MedicineResourceRequest(
    @NotBlank(message = "El nombre del medicamento o insumo es obligatorio")
    @Size(min = 2, max = 180)
    String name,

    @NotBlank(message = "La categoría es obligatoria")
    String category,

    @NotBlank(message = "El establecimiento o centro de salud es obligatorio")
    @Size(min = 2, max = 160)
    @JsonProperty("pharmacy_name")
    String pharmacyName,

    @NotBlank(message = "El distrito es obligatorio")
    @Size(min = 2, max = 100)
    String district,

    @NotBlank(message = "La dirección es obligatoria")
    @Size(min = 3, max = 255)
    String address,

    @NotNull(message = "El precio referencial es obligatorio")
    @DecimalMin(value = "0.0", message = "El precio no puede ser negativo")
    @JsonProperty("reference_price_pen")
    Double referencePricePen,

    @NotBlank(message = "El estado de stock es obligatorio")
    @JsonProperty("stock_status")
    String stockStatus,

    @JsonProperty("requires_prescription")
    Boolean requiresPrescription,

    @JsonProperty("delivery_available")
    Boolean deliveryAvailable,

    @NotBlank(message = "El teléfono de contacto es obligatorio")
    @Size(min = 6, max = 40)
    @JsonProperty("contact_phone")
    String contactPhone,

    @JsonProperty("source_citation")
    String sourceCitation
) {
}
