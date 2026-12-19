package com.medicare.Services;

import com.medicare.Models.Pharmacy.DispenseRecord;
import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Pharmacy.PrescriptionStatus;
import com.medicare.Models.Pharmacy.StockStatus;
import com.medicare.Models.Roles.Action;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.util.Collections;
import java.util.List;
import java.util.Map;

public class PharmacyService extends ObservableService {
    private final DataStore<Medication> medicationStore;
    private final DataStore<Prescription> prescriptionStore;
    private final DataStore<DispenseRecord> dispenseRecordStore;
    private final List<Medication> medications;
    private final List<Prescription> prescriptions;
    private final List<DispenseRecord> dispenseRecords;
    private final AuthService authService;

    public PharmacyService(AuthService authService) {
        this.medicationStore = new DataStore<>("medications");
        this.prescriptionStore = new DataStore<>("prescriptions");
        this.dispenseRecordStore = new DataStore<>("dispenseRecords");
        this.medications = medicationStore.load();
        this.prescriptions = prescriptionStore.load();
        this.dispenseRecords = dispenseRecordStore.load();
        this.authService = authService;
    }

    // --- Medication Queries ---

    public List<Medication> getMedications() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return Collections.unmodifiableList(medications);
    }

    public List<Medication> getActiveMedications() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return medications.stream()
                .filter(Medication::isActive)
                .toList();
    }

    public Medication findMedicationById(String id) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return medications.stream()
                .filter(m -> id.equals(m.getMedicationID()))
                .findFirst()
                .orElse(null);
    }

    public List<Medication> searchMedications(String query) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (query == null || query.isBlank()) {
            return getActiveMedications();
        }
        String q = query.trim().toLowerCase();
        return medications.stream()
                .filter(Medication::isActive)
                .filter(m -> m.getName().toLowerCase().contains(q)
                        || m.getCategory().toLowerCase().contains(q)
                        || m.getMedicationID().equalsIgnoreCase(q))
                .toList();
    }

    public List<Medication> getLowStockMedications() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return medications.stream()
                .filter(Medication::isActive)
                .filter(m -> m.getStockStatus() == StockStatus.LOW_STOCK)
                .toList();
    }

    public List<Medication> getOutOfStockMedications() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return medications.stream()
                .filter(Medication::isActive)
                .filter(m -> m.getStockStatus() == StockStatus.OUT_OF_STOCK)
                .toList();
    }

    public boolean hasSufficientStock(String medicationId, int quantity) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (quantity <= 0) {
            return false;
        }
        Medication med = findMedicationById(medicationId);
        return med != null && med.isActive() && med.getStockQuantity() >= quantity;
    }

    // --- Medication Mutations ---

    public void addMedication(Medication medication) {
        authService.requireAuthorization(Route.PHARMACY, Action.WRITE);
        if (medication == null) {
            throw new IllegalArgumentException("Medication cannot be null");
        }
        boolean exists = medications.stream()
                .anyMatch(m -> m.isActive() && m.getName().equalsIgnoreCase(medication.getName()));
        if (exists) {
            throw new IllegalArgumentException("Medication already exists: " + medication.getName());
        }
        medications.add(medication);
        medicationStore.save(medications);
        notifyObservers();
        ActivityLog.getInstance().record("Medication added: " + medication.getName());
    }

    public void updateMedication(
            String medicationId,
            String name,
            String category,
            int reorderLevel,
            double unitPrice) {
        authService.requireAuthorization(Route.PHARMACY, Action.UPDATE);
        Medication med = findMedicationById(medicationId);
        if (med == null) {
            throw new IllegalArgumentException("Medication not found: " + medicationId);
        }
        if (name != null && !name.isBlank()) {
            String trimmedName = name.trim();
            boolean duplicate = medications.stream()
                    .anyMatch(m -> m.isActive()
                            && !m.getMedicationID().equals(med.getMedicationID())
                            && m.getName().equalsIgnoreCase(trimmedName));
            if (duplicate) {
                throw new IllegalArgumentException("Medication already exists: " + trimmedName);
            }
        }

        med.setName(name);
        med.setCategory(category);
        med.setReorderLevel(reorderLevel);
        med.setUnitPrice(unitPrice);
        medicationStore.save(medications);
        notifyObservers();
    }

    public void addStock(String medicationId, int quantity) {
        authService.requireAuthorization(Route.PHARMACY, Action.UPDATE);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Restock quantity must be positive");
        }
        Medication med = findMedicationById(medicationId);
        if (med == null || !med.isActive()) {
            throw new IllegalArgumentException("Active medication not found: " + medicationId);
        }
        med.setStockQuantity(med.getStockQuantity() + quantity);
        medicationStore.save(medications);
        notifyObservers();
        ActivityLog.getInstance().record("Restocked " + med.getName() + " (+" + quantity + ")");
    }

    public void deleteMedication(String medicationId) {
        authService.requireAuthorization(Route.PHARMACY, Action.DELETE);
        Medication med = findMedicationById(medicationId);
        if (med == null) {
            throw new IllegalArgumentException("Medication not found: " + medicationId);
        }
        med.setActive(false);
        medicationStore.save(medications);
        notifyObservers();
    }

    // --- Prescription Queries & Lifecycle ---

    public List<Prescription> getPrescriptions() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return Collections.unmodifiableList(prescriptions);
    }

    public Prescription findPrescriptionById(String id) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return prescriptions.stream()
                .filter(p -> id.equals(p.getId()))
                .findFirst()
                .orElse(null);
    }

    public List<Prescription> getPendingPrescriptions() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return prescriptions.stream()
                .filter(p -> p.getStatus() == PrescriptionStatus.PENDING
                        || p.getStatus() == PrescriptionStatus.PARTIALLY_FULFILLED)
                .toList();
    }

    public List<Prescription> getPrescriptionsByConsultationId(String consultationId) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (consultationId == null || consultationId.isBlank()) {
            return List.of();
        }
        return prescriptions.stream()
                .filter(p -> consultationId.equals(p.getConsultationId()))
                .toList();
    }

    public List<Prescription> getPrescriptionsByStatus(PrescriptionStatus status) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (status == null) {
            return List.of();
        }
        return prescriptions.stream()
                .filter(p -> p.getStatus() == status)
                .toList();
    }

    public Prescription createPrescription(Prescription prescription) {
        // TODO: switch to Route.CONSULTATIONS once consultations.fxml exists
        // Consultation validation and linking are handled by ConsultationService
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription cannot be null");
        }
        if (findPrescriptionById(prescription.getId()) != null) {
            throw new IllegalArgumentException("Prescription already exists: " + prescription.getId());
        }
        Medication med = findMedicationById(prescription.getMedicationId());
        if (med == null || !med.isActive()) {
            throw new IllegalArgumentException("Active medication not found: " + prescription.getMedicationId());
        }
        prescriptions.add(prescription);
        prescriptionStore.save(prescriptions);
        notifyObservers();
        ActivityLog.getInstance().record("Prescription created for " + med.getName());
        return prescription;
    }

    public void rejectPrescription(String prescriptionId, String reason) {
        authService.requireAuthorization(Route.PHARMACY, Action.UPDATE);
        if (reason == null || reason.isBlank()) {
            throw new IllegalArgumentException("Rejection reason cannot be blank");
        }
        Prescription prescription = findPrescriptionById(prescriptionId);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found: " + prescriptionId);
        }
        PrescriptionStatus prevStatus = prescription.getStatus();
        if (prevStatus != PrescriptionStatus.PENDING && prevStatus != PrescriptionStatus.PARTIALLY_FULFILLED) {
            throw new IllegalStateException("Cannot reject prescription with status: " + prevStatus);
        }
        
        prescription.setStatus(PrescriptionStatus.REJECTED);
        prescription.setRejectionReason(reason);
        prescriptionStore.save(prescriptions);
        notifyObservers();
        ActivityLog.getInstance().record("Prescription rejected");
    }

    // --- Dispensing ---

    public DispenseRecord dispense(String prescriptionId, int quantity) {
        authService.requireAuthorization(Route.PHARMACY, Action.WRITE);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Dispense quantity must be positive");
        }
        Prescription prescription = findPrescriptionById(prescriptionId);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found: " + prescriptionId);
        }
        PrescriptionStatus prevStatus = prescription.getStatus();
        if (prevStatus != PrescriptionStatus.PENDING && prevStatus != PrescriptionStatus.PARTIALLY_FULFILLED) {
            throw new IllegalStateException("Cannot dispense prescription with status: " + prevStatus);
        }

        int remaining = prescription.getQuantityPrescribed() - prescription.getQuantityDispensed();
        if (quantity > remaining) {
            throw new IllegalArgumentException(
                    "Cannot dispense " + quantity + " units; only " + remaining + " remaining on prescription");
        }

        Medication med = findMedicationById(prescription.getMedicationId());
        if (med == null || !med.isActive()) {
            throw new IllegalStateException("Medication is unavailable: " + prescription.getMedicationId());
        }
        if (med.getStockQuantity() < quantity) {
            throw new IllegalStateException(
                    "Insufficient stock for " + med.getName() + ": requested " + quantity + ", available "
                            + med.getStockQuantity());
        }

        String pharmacistId = authService.getCurrentUser().getId();
        DispenseRecord record = new DispenseRecord(prescription.getId(), med.getMedicationID(), pharmacistId, quantity);

        med.setStockQuantity(med.getStockQuantity() - quantity);
        int newDispensed = prescription.getQuantityDispensed() + quantity;
        prescription.setQuantityDispensed(newDispensed);
        prescription.setStatus(
                newDispensed == prescription.getQuantityPrescribed()
                        ? PrescriptionStatus.DISPENSED
                        : PrescriptionStatus.PARTIALLY_FULFILLED);
        dispenseRecords.add(record);

        DataStore.saveAll(Map.of(
                medicationStore, medications,
                prescriptionStore, prescriptions,
                dispenseRecordStore, dispenseRecords));
        notifyObservers();
        ActivityLog.getInstance().record("Prescription dispensed: " + med.getName() + " x" + quantity);
        return record;
    }

    // --- Dispense Record Queries ---

    public List<DispenseRecord> getDispenseRecords() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return Collections.unmodifiableList(dispenseRecords);
    }

    public List<DispenseRecord> getDispenseRecordsByPrescriptionId(String prescriptionId) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (prescriptionId == null || prescriptionId.isBlank()) {
            return List.of();
        }
        return dispenseRecords.stream()
                .filter(r -> prescriptionId.equals(r.getPrescriptionId()))
                .toList();
    }

    public List<DispenseRecord> getDispenseRecordsByMedicationId(String medicationId) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        if (medicationId == null || medicationId.isBlank()) {
            return List.of();
        }
        return dispenseRecords.stream()
                .filter(r -> medicationId.equals(r.getMedicationId()))
                .toList();
    }
}
