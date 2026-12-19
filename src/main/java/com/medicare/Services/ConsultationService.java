package com.medicare.Services;

import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VisitType;
import com.medicare.Models.Clinical.VitalSigns;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class ConsultationService {
    private final DataStore<Consultation> consultationStore;
    private final List<Consultation> consultations;
    private final AuthService authService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final PharmacyService pharmacyService;

    public ConsultationService(
            AuthService authService,
            PatientService patientService,
            DoctorService doctorService,
            PharmacyService pharmacyService) {
        this.consultationStore = new DataStore<>("consultations");
        this.consultations = consultationStore.load();
        this.authService = authService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.pharmacyService = pharmacyService;
    }

    // --- Queries ---

    public List<Consultation> getConsultations() {
        // TODO: switch to Route.CONSULTATIONS once consultations.fxml exists
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return Collections.unmodifiableList(consultations);
    }

    public Consultation findById(String id) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return consultations.stream()
                .filter(c -> id.equals(c.getID()))
                .findFirst()
                .orElse(null);
    }

    public Consultation findByAppointmentId(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (appointmentId == null || appointmentId.isBlank()) {
            return null;
        }
        return consultations.stream()
                .filter(c -> appointmentId.equals(c.getAppointmentID()))
                .findFirst()
                .orElse(null);
    }

    public List<Consultation> getConsultationsByPatient(String patientId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (patientId == null || patientId.isBlank()) {
            return List.of();
        }
        return consultations.stream()
                .filter(c -> patientId.equals(c.getPatientID()))
                .toList();
    }

    public List<Consultation> getConsultationsByDoctor(String doctorId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (doctorId == null || doctorId.isBlank()) {
            return List.of();
        }
        return consultations.stream()
                .filter(c -> doctorId.equals(c.getDoctorID()))
                .toList();
    }

    public List<Consultation> getActiveConsultations() {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return consultations.stream()
                .filter(c -> !c.isCompleted())
                .toList();
    }

    public List<Consultation> getCompletedConsultations() {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return consultations.stream()
                .filter(Consultation::isCompleted)
                .toList();
    }

    public MedicalFile getPatientMedicalFile(String patientId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return patientService.getMedicalFile(patientId);
    }

    public List<Prescription> getPrescriptions(String consultationId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (findById(consultationId) == null) {
            return List.of();
        }
        return pharmacyService.getPrescriptionsByConsultationId(consultationId);
    }

    // --- Lifecycle & Mutations ---

    public Consultation startConsultation(
            String appointmentId,
            String patientId,
            String doctorId,
            VisitType visitType) {
        // TODO: switch to Route.CONSULTATIONS once consultations.fxml exists
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (appointmentId == null || appointmentId.isBlank()) {
            throw new IllegalArgumentException("Appointment ID cannot be blank");
        }
        if (visitType == null) {
            throw new IllegalArgumentException("Visit type cannot be null");
        }

        Patient patient = patientService.findById(patientId);
        if (patient == null || !patient.isActive()) {
            throw new IllegalArgumentException("Active patient not found: " + patientId);
        }
        Doctor doctor = doctorService.findById(doctorId);
        if (doctor == null || !doctor.isActive()) {
            throw new IllegalArgumentException("Active doctor not found: " + doctorId);
        }

        String trimmedAppointmentId = appointmentId.trim();
        if (findByAppointmentId(trimmedAppointmentId) != null) {
            throw new IllegalStateException("Consultation already exists for appointment: " + trimmedAppointmentId);
        }
        // TODO: validate appointment is CHECKED_IN and transition to IN_PROGRESS once AppointmentService is implemented

        Consultation consultation = new Consultation();
        consultation.setAppointmentID(trimmedAppointmentId);
        consultation.setPatientID(patient.getID());
        consultation.setDoctorID(doctor.getID());
        consultation.setVisitType(visitType);
        consultation.setDateTime(LocalDateTime.now());
        consultation.setCompleted(false);

        consultations.add(consultation);
        consultationStore.save(consultations);
        return consultation;
    }

    public void updateConsultation(
            String consultationId,
            VitalSigns vitalSigns,
            String symptoms,
            String diagnosis,
            String notes,
            List<String> medicalTests) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Consultation consultation = requireOpenConsultation(consultationId);

        consultation.setVitalSigns(vitalSigns);
        consultation.setSymptoms(symptoms == null ? null : symptoms.trim());
        consultation.setDiagnosis(diagnosis == null ? null : diagnosis.trim());
        consultation.setNotes(notes == null ? null : notes.trim());
        consultation.setMedicalTests(medicalTests);

        consultationStore.save(consultations);
    }

    public void addPrescription(String consultationId, String prescriptionId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Consultation consultation = requireOpenConsultation(consultationId);
        if (prescriptionId == null || prescriptionId.isBlank()) {
            throw new IllegalArgumentException("Prescription ID cannot be blank");
        }

        Prescription prescription = pharmacyService.findPrescriptionById(prescriptionId.trim());
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription not found: " + prescriptionId);
        }
        if (!consultation.getID().equals(prescription.getConsultationId())) {
            throw new IllegalArgumentException("Prescription does not belong to consultation: " + consultationId);
        }
        if (consultation.getPrescriptionIDs().contains(prescription.getId())) {
            return;
        }

        consultation.addPrescriptionID(prescription.getId());
        consultationStore.save(consultations);
    }

    public void completeConsultation(String consultationId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Consultation consultation = requireOpenConsultation(consultationId);

        consultation.setCompleted(true);
        // TODO: transition linked appointment to COMPLETED once AppointmentService is implemented
        consultationStore.save(consultations);
    }

    public void linkInvoice(String consultationId, String invoiceId) {
        // TODO: switch to Route.BILLING once billing route exists
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (invoiceId == null || invoiceId.isBlank()) {
            throw new IllegalArgumentException("Invoice ID cannot be blank");
        }
        Consultation consultation = findById(consultationId);
        if (consultation == null) {
            throw new IllegalArgumentException("Consultation not found: " + consultationId);
        }
        if (consultation.getInvoiceID() != null && !consultation.getInvoiceID().isBlank()) {
            throw new IllegalStateException("Consultation already has an invoice linked: " + consultation.getInvoiceID());
        }

        consultation.setInvoiceID(invoiceId.trim());
        consultationStore.save(consultations);
    }

    private Consultation requireOpenConsultation(String consultationId) {
        Consultation consultation = findById(consultationId);
        if (consultation == null) {
            throw new IllegalArgumentException("Consultation not found: " + consultationId);
        }
        if (consultation.isCompleted()) {
            throw new IllegalStateException("Cannot modify a completed consultation: " + consultationId);
        }
        return consultation;
    }
}
