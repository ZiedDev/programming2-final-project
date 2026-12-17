package com.medicare.Services;

import com.medicare.Exceptions.DataPersistenceException;
import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
// Owns: DataStore<Patient>
// Handles: patient registration, updates, search, medical file lookup (PDF Sec 4.1)
public class PatientService {
    private final DataStore<Patient> patientStore;
    private final List<Patient> patients;
    private final AuthService authService;

    public PatientService(AuthService authService) throws DataPersistenceException {
        this.patientStore = new DataStore<>("patients");
        this.patients = patientStore.load();
        this.authService = authService;
    }

    public List<Patient> getPatients() {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return Collections.unmodifiableList(patients);
    }

    public List<Patient> getActivePatients() {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return patients.stream().filter(Patient::isActive).toList();
    }

    public Patient findById(String id) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return patients.stream()
                .filter(p -> id.equals(p.getID()))
                .findFirst()
                .orElse(null);
    }

    public List<Patient> searchPatients(String query) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (query == null || query.isBlank()) {
            return Collections.unmodifiableList(patients);
        }
        String q = query.trim().toLowerCase();
        return patients.stream()
                .filter(p -> p.getName().toLowerCase().contains(q)
                        || p.getPhone().toLowerCase().contains(q)
                        || p.getID().equalsIgnoreCase(q))
                .toList();
    }

    public MedicalFile getMedicalFile(String patientId) {
        Patient patient = findById(patientId);
        return patient == null ? null : patient.getMedicalFile();
    }

    public void registerPatient(Patient patient) throws DataPersistenceException {
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null");
        }
        boolean exists = patients.stream()
                .anyMatch(p -> p.getName().equalsIgnoreCase(patient.getName())
                        && p.getPhone().equalsIgnoreCase(patient.getPhone()));
        if (exists) {
            throw new IllegalArgumentException(
                    "Patient already exists with the same name and phone: " + patient.getName() + " (" + patient.getPhone() + ")");
        }
        patients.add(patient);
        try {
            patientStore.save(patients);
        } catch (DataPersistenceException e) {
            patients.remove(patients.size() - 1);
            throw e;
        }
    }

    public void updatePatient(
            String patientId,
            String name,
            String phone,
            String address,
            LocalDate dob,
            String emergencyContact) throws DataPersistenceException {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Patient patient = findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        if (name != null && !name.isBlank() && phone != null && !phone.isBlank()) {
            String trimmedName = name.trim();
            String trimmedPhone = phone.trim();
            boolean duplicate = patients.stream()
                    .anyMatch(p -> !p.getID().equals(patient.getID())
                            && p.getName().equalsIgnoreCase(trimmedName)
                            && p.getPhone().equalsIgnoreCase(trimmedPhone));
            if (duplicate) {
                throw new IllegalArgumentException(
                        "Patient already exists with the same name and phone: " + trimmedName + " (" + trimmedPhone + ")");
            }
        }

        String prevName = patient.getName();
        String prevPhone = patient.getPhone();
        String prevAddress = patient.getAddress();
        LocalDate prevDob = patient.getDob();
        String prevEmergency = patient.getEmergencyContact();

        try {
            patient.setName(name);
            patient.setPhone(phone);
            patient.setAddress(address);
            patient.setDob(dob);
            patient.setEmergencyContact(emergencyContact);
            patientStore.save(patients);
        } catch (RuntimeException | DataPersistenceException e) {
            patient.setName(prevName);
            patient.setPhone(prevPhone);
            patient.setAddress(prevAddress);
            patient.setDob(prevDob);
            patient.setEmergencyContact(prevEmergency);
            throw e;
        }
    }

    public void updateMedicalFile(
            String patientId,
            List<String> allergies,
            List<String> chronicConditions,
            String medicalHistory) throws DataPersistenceException {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Patient patient = findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }

        MedicalFile file = patient.getMedicalFile();
        List<String> prevAllergies = new ArrayList<>(file.getAllergies());
        List<String> prevConditions = new ArrayList<>(file.getChronicConditions());
        String prevHistory = file.getMedicalHistory();

        file.setAllergies(allergies);
        file.setChronicConditions(chronicConditions);
        file.setMedicalHistory(medicalHistory);

        try {
            patientStore.save(patients);
        } catch (DataPersistenceException e) {
            file.setAllergies(prevAllergies);
            file.setChronicConditions(prevConditions);
            file.setMedicalHistory(prevHistory);
            throw e;
        }
    }

    public void deletePatient(String patientId) throws DataPersistenceException {
        authService.requireAuthorization(Route.PATIENTS, Action.DELETE);
        Patient patient = findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        boolean prevActive = patient.isActive();
        patient.setActive(false);
        try {
            patientStore.save(patients);
        } catch (DataPersistenceException e) {
            patient.setActive(prevActive);
            throw e;
        }
    }
}
