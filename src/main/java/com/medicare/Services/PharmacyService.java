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
// Owns: DataStore<Medication>, DataStore<Prescription>, DataStore<DispenseRecord>
// Handles: pending prescriptions, stock checks, full/partial dispensing, inventory updates (PDF Sec 4.6)
public class PharmacyService {
    private final DataStore<Medication> medicationStore;
    private final DataStore<Prescription> prescriptionStore;
    private final DataStore<DispenseRecord> dispenseRecordStore;
    private final AuthService authService;
    
    public PharmacyService(AuthService authService) throws DataPersistenceException {
        this.medicationStore = new DataStore<>("medications");
        this.prescriptionStore = new DataStore<>("prescriptions");
        this.dispenseRecordStore = new DataStore<>("dispenseRecords");
        this.authService = authService;
    }
    // public List<Medication> getMedications(){
    //     authService.requireAuthorization(Route.PHARMACY, Action.READ);
    //     return medicationStore.load();
    // }
}
