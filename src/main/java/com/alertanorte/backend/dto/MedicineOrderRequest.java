package com.alertanorte.backend.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record MedicineOrderRequest(
    @NotNull(message = "medicine_id es obligatorio")
    @JsonProperty("medicine_id")
    Long medicineId,

    @NotNull(message = "La cantidad es obligatoria")
    @Min(value = 1, message = "La cantidad mínima es 1")
    @Max(value = 20, message = "La cantidad máxima por pedido es 20")
    Integer quantity,

    @NotBlank(message = "Tu nombre es obligatorio")
    @Size(min = 2, max = 120)
    @JsonProperty("requester_name")
    String requesterName,

    @NotBlank(message = "Tu teléfono es obligatorio")
    @Size(min = 6, max = 40)
    @JsonProperty("requester_phone")
    String requesterPhone,

    @NotBlank(message = "La dirección o punto de entrega es obligatoria")
    @Size(min = 4, max = 255)
    @JsonProperty("delivery_address")
    String deliveryAddress
) {
}
