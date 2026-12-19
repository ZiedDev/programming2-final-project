package com.medicare.Services;

import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VitalSigns;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.List;

public class ConsultationService extends ObservableService {
    private final DataStore<Consultation> consultationStore;
    private final List<Consultation> consultations;
    private final AuthService authService;
    private final PatientService patientService;
    private final DoctorService doctorService;
    private final PharmacyService pharmacyService;
    private final AppointmentService appointmentService;

    public ConsultationService(
            AuthService authService,
            PatientService patientService,
            DoctorService doctorService,
            PharmacyService pharmacyService,
            AppointmentService appointmentService) {
        this.consultationStore = new DataStore<>("consultations");
        this.consultations = consultationStore.load();
        this.authService = authService;
        this.patientService = patientService;
        this.doctorService = doctorService;
        this.pharmacyService = pharmacyService;
        this.appointmentService = appointmentService;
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

    public Consultation getActiveConsultationByDoctor(String doctorId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (doctorId == null || doctorId.isBlank()) {
            return null;
        }
        return consultations.stream()
                .filter(c -> !c.isCompleted() && doctorId.equals(c.getDoctorID()))
                .findFirst()
                .orElse(null);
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

    public Consultation startConsultation(String appointmentId) {
        // TODO: switch to Route.CONSULTATIONS once consultations.fxml exists
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = appointmentService.findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Cannot start consultation for appointment with status: " + appointment.getStatus());
        }
        if (findByAppointmentId(appointment.getID()) != null) {
            throw new IllegalStateException("Consultation already exists for appointment: " + appointment.getID());
        }

        Patient patient = patientService.findById(appointment.getPatientID());
        if (patient == null || !patient.isActive()) {
            throw new IllegalArgumentException("Active patient not found: " + appointment.getPatientID());
        }
        Doctor doctor = doctorService.findById(appointment.getDoctorID());
        if (doctor == null || !doctor.isActive()) {
            throw new IllegalArgumentException("Active doctor not found: " + appointment.getDoctorID());
        }
        if (getActiveConsultationByDoctor(doctor.getID()) != null) {
            throw new IllegalStateException("Doctor already has an active consultation");
        }

        Consultation consultation = new Consultation();
        consultation.setAppointmentID(appointment.getID());
        consultation.setPatientID(patient.getID());
        consultation.setDoctorID(doctor.getID());
        consultation.setVisitType(appointment.getVisitType());
        consultation.setDateTime(LocalDateTime.now());
        consultation.setCompleted(false);

        consultations.add(consultation);
        consultationStore.save(consultations);
        appointmentService.markInProgress(appointment.getID(), consultation.getID());
        notifyObservers();
        ActivityLog.getInstance().record("Consultation started for " + patient.getName());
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
        notifyObservers();
    }

    public void addPrescription(Prescription prescription) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (prescription == null) {
            throw new IllegalArgumentException("Prescription cannot be null");
        }
        Consultation consultation = requireOpenConsultation(prescription.getConsultationId());
        if (consultation.getPrescriptionIDs().contains(prescription.getId())) {
            return;
        }

        pharmacyService.createPrescription(prescription);
        consultation.addPrescriptionID(prescription.getId());
        consultationStore.save(consultations);
        notifyObservers();
    }

    public void completeConsultation(String consultationId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Consultation consultation = requireOpenConsultation(consultationId);

        consultation.setCompleted(true);
        consultationStore.save(consultations);
        appointmentService.markCompleted(consultation.getAppointmentID());
        notifyObservers();
        ActivityLog.getInstance().record("Consultation completed");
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
        notifyObservers();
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
