package com.alertanorte.backend.model;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name = "medicine_orders")
public class MedicineOrder {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "tracking_code", nullable = false, unique = true, length = 32)
    @JsonProperty("tracking_code")
    private String trackingCode;

    @Column(name = "medicine_id", nullable = false)
    @JsonProperty("medicine_id")
    private Long medicineId;

    @Column(name = "medicine_name", nullable = false, length = 180)
    @JsonProperty("medicine_name")
    private String medicineName;

    @Column(nullable = false)
    private Integer quantity;

    @Column(name = "requester_name", nullable = false, length = 120)
    @JsonProperty("requester_name")
    private String requesterName;

    @Column(name = "requester_phone", nullable = false, length = 40)
    @JsonProperty("requester_phone")
    private String requesterPhone;

    @Column(name = "delivery_address", nullable = false, length = 255)
    @JsonProperty("delivery_address")
    private String deliveryAddress;

    @Column(nullable = false, length = 32)
    private String status = "SOLICITADO";

    @Column(name = "created_at", nullable = false)
    @JsonProperty("created_at")
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private LocalDateTime createdAt;

    @PrePersist
    protected void onCreate() {
        if (this.createdAt == null) {
            this.createdAt = LocalDateTime.now();
        }
        if (this.status == null) {
            this.status = "SOLICITADO";
        }
    }

    public Long getId() {
        return id;
    }

    public String getTrackingCode() {
        return trackingCode;
    }

    public void setTrackingCode(String trackingCode) {
        this.trackingCode = trackingCode;
    }

    public Long getMedicineId() {
        return medicineId;
    }

    public void setMedicineId(Long medicineId) {
        this.medicineId = medicineId;
    }

    public String getMedicineName() {
        return medicineName;
    }

    public void setMedicineName(String medicineName) {
        this.medicineName = medicineName;
    }

    public Integer getQuantity() {
        return quantity;
    }

    public void setQuantity(Integer quantity) {
        this.quantity = quantity;
    }

    public String getRequesterName() {
        return requesterName;
    }

    public void setRequesterName(String requesterName) {
        this.requesterName = requesterName;
    }

    public String getRequesterPhone() {
        return requesterPhone;
    }

    public void setRequesterPhone(String requesterPhone) {
        this.requesterPhone = requesterPhone;
    }

    public String getDeliveryAddress() {
        return deliveryAddress;
    }

    public void setDeliveryAddress(String deliveryAddress) {
        this.deliveryAddress = deliveryAddress;
    }

    public String getStatus() {
        return status;
    }

    public void setStatus(String status) {
        this.status = status;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
