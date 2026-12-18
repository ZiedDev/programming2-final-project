package com.medicare.Services;

import com.medicare.Exceptions.DataPersistenceException;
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

// Owns: DataStore<Medication>, DataStore<Prescription>, DataStore<DispenseRecord>
// Handles: pending prescriptions, stock checks, full/partial dispensing, inventory updates (PDF Sec 4.6)
public class PharmacyService {
    private final DataStore<Medication> medicationStore;
    private final DataStore<Prescription> prescriptionStore;
    private final DataStore<DispenseRecord> dispenseRecordStore;
    private final List<Medication> medications;
    private final List<Prescription> prescriptions;
    private final List<DispenseRecord> dispenseRecords;
    private final AuthService authService;

    public PharmacyService(AuthService authService) throws DataPersistenceException {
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

    public void addMedication(Medication medication) throws DataPersistenceException {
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
        try {
            medicationStore.save(medications);
        } catch (DataPersistenceException e) {
            medications.remove(medications.size() - 1);
            throw e;
        }
    }

    public void updateMedication(
            String medicationId,
            String name,
            String category,
            int reorderLevel,
            double unitPrice) throws DataPersistenceException {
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

        String prevName = med.getName();
        String prevCategory = med.getCategory();
        int prevReorder = med.getReorderLevel();
        double prevPrice = med.getUnitPrice();

        try {
            med.setName(name);
            med.setCategory(category);
            med.setReorderLevel(reorderLevel);
            med.setUnitPrice(unitPrice);
            medicationStore.save(medications);
        } catch (RuntimeException | DataPersistenceException e) {
            med.setName(prevName);
            med.setCategory(prevCategory);
            med.setReorderLevel(prevReorder);
            med.setUnitPrice(prevPrice);
            throw e;
        }
    }

    public void addStock(String medicationId, int quantity) throws DataPersistenceException {
        authService.requireAuthorization(Route.PHARMACY, Action.UPDATE);
        if (quantity <= 0) {
            throw new IllegalArgumentException("Restock quantity must be positive");
        }
        Medication med = findMedicationById(medicationId);
        if (med == null || !med.isActive()) {
            throw new IllegalArgumentException("Active medication not found: " + medicationId);
        }
        int prevStock = med.getStockQuantity();
        med.setStockQuantity(prevStock + quantity);
        try {
            medicationStore.save(medications);
        } catch (DataPersistenceException e) {
            med.setStockQuantity(prevStock);
            throw e;
        }
    }

    public void deleteMedication(String medicationId) throws DataPersistenceException {
        authService.requireAuthorization(Route.PHARMACY, Action.DELETE);
        Medication med = findMedicationById(medicationId);
        if (med == null) {
            throw new IllegalArgumentException("Medication not found: " + medicationId);
        }
        boolean prevActive = med.isActive();
        med.setActive(false);
        try {
            medicationStore.save(medications);
        } catch (DataPersistenceException e) {
            med.setActive(prevActive);
            throw e;
        }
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

    public void createPrescription(Prescription prescription) throws DataPersistenceException {
        // TODO: switch to Route.Another when a valid another is made
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription cannot be null");
        }
        Medication med = findMedicationById(prescription.getMedicationId());
        if (med == null || !med.isActive()) {
            throw new IllegalArgumentException("Active medication not found: " + prescription.getMedicationId());
        }
        prescriptions.add(prescription);
        try {
            prescriptionStore.save(prescriptions);
        } catch (DataPersistenceException e) {
            prescriptions.remove(prescriptions.size() - 1);
            throw e;
        }
    }

    public void rejectPrescription(String prescriptionId, String reason) throws DataPersistenceException {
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

        String prevReason = prescription.getRejectionReason();
        prescription.setStatus(PrescriptionStatus.REJECTED);
        prescription.setRejectionReason(reason);
        try {
            prescriptionStore.save(prescriptions);
        } catch (DataPersistenceException e) {
            prescription.setStatus(prevStatus);
            prescription.setRejectionReason(prevReason);
            throw e;
        }
    }

    // --- Dispensing ---

    public DispenseRecord dispense(String prescriptionId, int quantity) throws DataPersistenceException {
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
                    "Insufficient stock for " + med.getName() + ": requested " + quantity + ", available " + med.getStockQuantity());
        }

        int prevStock = med.getStockQuantity();
        int prevDispensed = prescription.getQuantityDispensed();
        String pharmacistId = authService.getCurrentUser().getId();
        DispenseRecord record = new DispenseRecord(prescription.getId(), med.getMedicationID(), pharmacistId, quantity);

        med.setStockQuantity(prevStock - quantity);
        int newDispensed = prevDispensed + quantity;
        prescription.setQuantityDispensed(newDispensed);
        prescription.setStatus(
                newDispensed == prescription.getQuantityPrescribed()
                        ? PrescriptionStatus.DISPENSED
                        : PrescriptionStatus.PARTIALLY_FULFILLED);
        dispenseRecords.add(record);

        boolean medSaved = false;
        boolean prescriptionSaved = false;
        try {
            medicationStore.save(medications);
            medSaved = true;
            prescriptionStore.save(prescriptions);
            prescriptionSaved = true;
            dispenseRecordStore.save(dispenseRecords);
            return record;
        } catch (DataPersistenceException e) {
            med.setStockQuantity(prevStock);
            prescription.setQuantityDispensed(prevDispensed);
            prescription.setStatus(prevStatus);
            dispenseRecords.remove(dispenseRecords.size() - 1);

            if (medSaved) {
                try {
                    medicationStore.save(medications);
                } catch (DataPersistenceException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            if (prescriptionSaved) {
                try {
                    prescriptionStore.save(prescriptions);
                } catch (DataPersistenceException rollbackEx) {
                    e.addSuppressed(rollbackEx);
                }
            }
            throw e;
        }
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
