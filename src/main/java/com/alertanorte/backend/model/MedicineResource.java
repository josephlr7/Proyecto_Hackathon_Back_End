package com.alertanorte.backend.model;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.persistence.*;

@Entity
@Table(name = "medicine_resources")
public class MedicineResource {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, length = 180)
    private String name;

    @Column(nullable = false, length = 40)
    private String category;

    @Column(name = "pharmacy_name", nullable = false, length = 160)
    @JsonProperty("pharmacy_name")
    private String pharmacyName;

    @Column(nullable = false, length = 100)
    private String district;

    @Column(nullable = false, length = 255)
    private String address;

    @Column(name = "reference_price_pen", nullable = false)
    @JsonProperty("reference_price_pen")
    private Double referencePricePen;

    @Column(name = "stock_status", nullable = false, length = 30)
    @JsonProperty("stock_status")
    private String stockStatus;

    @Column(name = "requires_prescription", nullable = false)
    @JsonProperty("requires_prescription")
    private Boolean requiresPrescription = false;

    @Column(name = "delivery_available", nullable = false)
    @JsonProperty("delivery_available")
    private Boolean deliveryAvailable = true;

    @Column(name = "contact_phone", nullable = false, length = 40)
    @JsonProperty("contact_phone")
    private String contactPhone;

    @Column(name = "source_citation", nullable = false, length = 160)
    @JsonProperty("source_citation")
    private String sourceCitation;

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public String getPharmacyName() {
        return pharmacyName;
    }

    public void setPharmacyName(String pharmacyName) {
        this.pharmacyName = pharmacyName;
    }

    public String getDistrict() {
        return district;
    }

    public void setDistrict(String district) {
        this.district = district;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public Double getReferencePricePen() {
        return referencePricePen;
    }

    public void setReferencePricePen(Double referencePricePen) {
        this.referencePricePen = referencePricePen;
    }

    public String getStockStatus() {
        return stockStatus;
    }

    public void setStockStatus(String stockStatus) {
        this.stockStatus = stockStatus;
    }

    public Boolean getRequiresPrescription() {
        return requiresPrescription;
    }

    public void setRequiresPrescription(Boolean requiresPrescription) {
        this.requiresPrescription = requiresPrescription;
    }

    public Boolean getDeliveryAvailable() {
        return deliveryAvailable;
    }

    public void setDeliveryAvailable(Boolean deliveryAvailable) {
        this.deliveryAvailable = deliveryAvailable;
    }

    public String getContactPhone() {
        return contactPhone;
    }

    public void setContactPhone(String contactPhone) {
        this.contactPhone = contactPhone;
    }

    public String getSourceCitation() {
        return sourceCitation;
    }

    public void setSourceCitation(String sourceCitation) {
        this.sourceCitation = sourceCitation;
    }
}
