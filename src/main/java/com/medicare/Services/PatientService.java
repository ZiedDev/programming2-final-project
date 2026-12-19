package com.medicare.Services;

import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;

public class PatientService extends ObservableService {
    private final DataStore<Patient> patientStore;
    private final List<Patient> patients;
    private final AuthService authService;

    public PatientService(AuthService authService) {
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

    public void registerPatient(Patient patient) {
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        if (patient == null) {
            throw new IllegalArgumentException("Patient cannot be null");
        }
        String normalizedPhone = normalizePhone(patient.getPhone());
        boolean exists = patients.stream()
                .anyMatch(p -> p.getName().equalsIgnoreCase(patient.getName())
                        && normalizePhone(p.getPhone()).equals(normalizedPhone));
        if (exists) {
            throw new IllegalArgumentException(
                    "Patient already exists with the same name and phone: " + patient.getName() + " (" + patient.getPhone() + ")");
        }
        patients.add(patient);
        patientStore.save(patients);
        notifyObservers();
        ActivityLog.getInstance().record("New patient registered: " + patient.getName());
    }

    public void updatePatient(
            String patientId,
            String name,
            String phone,
            String address,
            LocalDate dob,
            String emergencyContact) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Patient patient = findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        if (name != null && !name.isBlank() && phone != null && !phone.isBlank()) {
            String trimmedName = name.trim();
            String trimmedPhone = phone.trim();
            String normalizedPhone = normalizePhone(trimmedPhone);
            boolean duplicate = patients.stream()
                    .anyMatch(p -> !p.getID().equals(patient.getID())
                            && p.getName().equalsIgnoreCase(trimmedName)
                            && normalizePhone(p.getPhone()).equals(normalizedPhone));
            if (duplicate) {
                throw new IllegalArgumentException(
                        "Patient already exists with the same name and phone: " + trimmedName + " (" + trimmedPhone + ")");
            }
        }

        patient.setName(name);
        patient.setPhone(phone);
        patient.setAddress(address);
        patient.setDob(dob);
        patient.setEmergencyContact(emergencyContact);
        patientStore.save(patients);
        notifyObservers();
        ActivityLog.getInstance().record("Patient updated: " + patient.getName());
    }

    public void updateMedicalFile(
            String patientId,
            List<String> allergies,
            List<String> chronicConditions,
            String medicalHistory) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Patient patient = findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }

        MedicalFile file = patient.getMedicalFile();
        file.setAllergies(allergies);
        file.setChronicConditions(chronicConditions);
        file.setMedicalHistory(medicalHistory);
        patientStore.save(patients);
        notifyObservers();
    }

    public void deletePatient(String patientId) {
        authService.requireAuthorization(Route.PATIENTS, Action.DELETE);
        changePatientState(patientId, false);
    }
    
    public void activatePatient(String patientId){
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        changePatientState(patientId,true);
    }

    private void changePatientState(String patientId, boolean state){
        Patient patient = findById(patientId);
        if (patient == null) {
            throw new IllegalArgumentException("Patient not found: " + patientId);
        }
        patient.setActive(state);
        patientStore.save(patients);
        notifyObservers();
        ActivityLog.getInstance().record("Patient deactivated: " + patient.getName());
    }

    private static String normalizePhone(String phone) {
        return phone == null ? "" : phone.replaceAll("\\D", "");
    }
}
