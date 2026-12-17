package com.medicare.Models.Pharmacy;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.UUID;

public class DispenseRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String prescriptionId;
    private String medicationId;
    private String pharmacistId;
    private int quantityDispensed;
    private LocalDateTime dispensedAt;

    public DispenseRecord(String prescriptionId, String medicationId, String pharmacistId, int quantityDispensed) {
        this(prescriptionId, medicationId, pharmacistId, quantityDispensed, LocalDateTime.now());
    }

    public DispenseRecord(String prescriptionId, String medicationId, String pharmacistId,
                          int quantityDispensed, LocalDateTime dispensedAt) {
        this.id = UUID.randomUUID().toString();
        setPrescriptionId(prescriptionId);
        setMedicationId(medicationId);
        setPharmacistId(pharmacistId);
        setQuantityDispensed(quantityDispensed);
        setDispensedAt(dispensedAt);
    }

    public String getId() {
        return id;
    }

    public String getPrescriptionId() {
        return prescriptionId;
    }

    public void setPrescriptionId(String prescriptionId) {
        if (prescriptionId == null || prescriptionId.isBlank()) {
            throw new IllegalArgumentException("Prescription ID cannot be blank");
        }
        this.prescriptionId = prescriptionId.trim();
    }

    public String getMedicationId() {
        return medicationId;
    }

    public void setMedicationId(String medicationId) {
        if (medicationId == null || medicationId.isBlank()) {
            throw new IllegalArgumentException("Medication ID cannot be blank");
        }
        this.medicationId = medicationId.trim();
    }

    public String getPharmacistId() {
        return pharmacistId;
    }

    public void setPharmacistId(String pharmacistId) {
        if (pharmacistId == null || pharmacistId.isBlank()) {
            throw new IllegalArgumentException("Pharmacist ID cannot be blank");
        }
        this.pharmacistId = pharmacistId.trim();
    }

    public int getQuantityDispensed() {
        return quantityDispensed;
    }

    public void setQuantityDispensed(int quantityDispensed) {
        if (quantityDispensed <= 0) {
            throw new IllegalArgumentException("Quantity dispensed must be positive");
        }
        this.quantityDispensed = quantityDispensed;
    }

    public LocalDateTime getDispensedAt() {
        return dispensedAt;
    }

    public void setDispensedAt(LocalDateTime dispensedAt) {
        if (dispensedAt == null) {
            throw new IllegalArgumentException("Dispensed timestamp cannot be null");
        }
        this.dispensedAt = dispensedAt;
    }

    @Override
    public String toString() {
        return "DispenseRecord{" +
                "id='" + id + '\'' +
                ", prescriptionId='" + prescriptionId + '\'' +
                ", medicationId='" + medicationId + '\'' +
                ", pharmacistId='" + pharmacistId + '\'' +
                ", quantityDispensed=" + quantityDispensed +
                ", dispensedAt=" + dispensedAt +
                '}';
    }
}
