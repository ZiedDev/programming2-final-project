package com.medicare.Models.Pharmacy;

import java.io.Serializable;
import java.util.UUID;

public class Prescription implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String consultationId;
    private String medicationId;
    private String dosage;
    private String frequency;
    private String duration;
    private String instructions;
    private int quantityPrescribed;
    private int quantityDispensed;
    private PrescriptionStatus status;
    private String rejectionReason;

    public Prescription(String consultationId, String medicationId, String dosage,
                        String frequency, String duration, String instructions, int quantityPrescribed) {
        this.id = UUID.randomUUID().toString();
        setConsultationId(consultationId);
        setMedicationId(medicationId);
        setDosage(dosage);
        setFrequency(frequency);
        setDuration(duration);
        setInstructions(instructions);
        setQuantityPrescribed(quantityPrescribed);
        this.quantityDispensed = 0;
        this.status = PrescriptionStatus.PENDING;
        this.rejectionReason = "";
    }

    public String getId() {
        return id;
    }

    public String getConsultationId() {
        return consultationId;
    }

    public void setConsultationId(String consultationId) {
        if (consultationId == null || consultationId.isBlank()) {
            throw new IllegalArgumentException("Consultation ID cannot be blank");
        }
        this.consultationId = consultationId.trim();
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

    public String getDosage() {
        return dosage;
    }

    public void setDosage(String dosage) {
        if (dosage == null || dosage.isBlank()) {
            throw new IllegalArgumentException("Dosage cannot be blank");
        }
        this.dosage = dosage.trim();
    }

    public String getFrequency() {
        return frequency;
    }

    public void setFrequency(String frequency) {
        if (frequency == null || frequency.isBlank()) {
            throw new IllegalArgumentException("Frequency cannot be blank");
        }
        this.frequency = frequency.trim();
    }

    public String getDuration() {
        return duration;
    }

    public void setDuration(String duration) {
        if (duration == null || duration.isBlank()) {
            throw new IllegalArgumentException("Duration cannot be blank");
        }
        this.duration = duration.trim();
    }

    public String getInstructions() {
        return instructions;
    }

    public void setInstructions(String instructions) {
        this.instructions = instructions == null ? "" : instructions.trim();
    }

    public int getQuantityPrescribed() {
        return quantityPrescribed;
    }

    public void setQuantityPrescribed(int quantityPrescribed) {
        if (quantityPrescribed <= 0) {
            throw new IllegalArgumentException("Quantity prescribed must be positive");
        }
        this.quantityPrescribed = quantityPrescribed;
    }

    public int getQuantityDispensed() {
        return quantityDispensed;
    }

    public void setQuantityDispensed(int quantityDispensed) {
        if (quantityDispensed < 0 || quantityDispensed > quantityPrescribed) {
            throw new IllegalArgumentException("Quantity dispensed must be between 0 and quantity prescribed");
        }
        this.quantityDispensed = quantityDispensed;
    }

    public PrescriptionStatus getStatus() {
        return status;
    }

    public void setStatus(PrescriptionStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Prescription status cannot be null");
        }
        this.status = status;
    }

    public String getRejectionReason() {
        return rejectionReason;
    }

    public void setRejectionReason(String rejectionReason) { //TODO: should i force this to be non blank ?
        this.rejectionReason = rejectionReason == null ? "" : rejectionReason.trim();
    }

    @Override
    public String toString() {
        return "Prescription{" +
                "id='" + id + '\'' +
                ", medicationId='" + medicationId + '\'' +
                ", dosage='" + dosage + '\'' +
                ", quantityDispensed=" + quantityDispensed + "/" + quantityPrescribed +
                ", status=" + status +
                '}';
    }
}
