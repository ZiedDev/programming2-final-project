package com.medicare.Services;

import com.medicare.Storage.DataStore;
import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Pharmacy.DispenseRecord;
import com.medicare.Exceptions.DataPersistenceException;
import com.medicare.Services.AuthService;
import java.util.List;
import com.medicare.Models.Roles.Action;
import com.medicare.ui.core.Route;
import java.util.Collections;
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

    public List<Medication> getMedications() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return Collections.unmodifiableList(medications);
    }

    public List<Prescription> getPrescriptions() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return Collections.unmodifiableList(prescriptions);
    }

    public List<DispenseRecord> getDispenseRecords() {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return Collections.unmodifiableList(dispenseRecords);
    }

    public List<Prescription> getPrescriptionsByConsultationID(String consultationId) {
        authService.requireAuthorization(Route.PHARMACY, Action.READ);
        return prescriptions.stream()
                .filter(p -> p.getConsultationId().equals(consultationId))
                .toList();
    }

    public void addDispenseRecord(DispenseRecord record) throws DataPersistenceException {
        authService.requireAuthorization(Route.PHARMACY, Action.WRITE);
        dispenseRecords.add(record);
        try {
            dispenseRecordStore.save(dispenseRecords);
        } catch (DataPersistenceException e) {
            dispenseRecords.remove(record); // Rollback in-memory addition if save fails
            throw e; // Rethrow the exception to be handled by the caller
        }
    }
}
