package com.medicare.Services;

import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.VisitType;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.QueueEntry;
import com.medicare.Models.Scheduling.QueuePriority;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

public class QueueService extends ObservableService {
    private final DataStore<QueueEntry> queueStore;
    private final List<QueueEntry> entries;
    private final AuthService authService;
    private final AppointmentService appointmentService;
    private final ConsultationService consultationService;

    public QueueService(
            AuthService authService,
            AppointmentService appointmentService,
            ConsultationService consultationService) {
        this.queueStore = new DataStore<>("queue");
        this.entries = queueStore.load();
        this.authService = authService;
        this.appointmentService = appointmentService;
        this.consultationService = consultationService;
    }

    // --- Queries ---

    public List<QueueEntry> getEntries() {
        authService.requireAuthorization(Route.QUEUE, Action.READ);
        return Collections.unmodifiableList(entries);
    }

    public QueueEntry findById(String id) {
        authService.requireAuthorization(Route.QUEUE, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return entries.stream()
                .filter(e -> id.equals(e.getID()))
                .findFirst()
                .orElse(null);
    }

    public QueueEntry findByAppointmentId(String appointmentId) {
        authService.requireAuthorization(Route.QUEUE, Action.READ);
        if (appointmentId == null || appointmentId.isBlank()) {
            return null;
        }
        return entries.stream()
                .filter(e -> appointmentId.equals(e.getAppointmentID()))
                .findFirst()
                .orElse(null);
    }

    public List<QueueEntry> getWaitingQueue() {
        authService.requireAuthorization(Route.QUEUE, Action.READ);
        return entries.stream()
                .filter(this::isCheckedIn)
                .sorted(Comparator.comparing(QueueEntry::getPriority, Comparator.reverseOrder())
                        .thenComparing(QueueEntry::getCheckedInAt))
                .toList();
    }

    public List<QueueEntry> getWaitingByDoctor(String doctorId) {
        if (doctorId == null || doctorId.isBlank()) {
            return List.of();
        }
        return getWaitingQueue().stream()
                .filter(e -> doctorId.equals(e.getDoctorID()))
                .toList();
    }

    public int getWaitingCount() {
        authService.requireAuthorization(Route.HOME, Action.READ);
        return (int) entries.stream().filter(this::isCheckedIn).count();
    }

    public long getAverageWaitMinutes() {
        authService.requireAuthorization(Route.HOME, Action.READ);
        LocalDateTime now = LocalDateTime.now();
        List<QueueEntry> waiting = entries.stream().filter(this::isCheckedIn).toList();
        if (waiting.isEmpty()) {
            return 0;
        }
        return Math.round(waiting.stream()
                .mapToLong(e -> Math.max(0, Duration.between(e.getCheckedInAt(), now).toMinutes()))
                .average()
                .orElse(0));
    }

    public boolean canCall(String entryId) {
        authService.requireAuthorization(Route.QUEUE, Action.READ);
        QueueEntry entry = findById(entryId);
        if (entry == null || !isCheckedIn(entry)) {
            return false;
        }
        if (consultationService.getActiveConsultationByDoctor(entry.getDoctorID()) != null) {
            return false;
        }
        List<QueueEntry> waiting = getWaitingByDoctor(entry.getDoctorID());
        return !waiting.isEmpty() && waiting.get(0).getID().equals(entry.getID());
    }

    // --- Actions ---

    public QueueEntry checkInAppointment(String appointmentId, QueuePriority priority) {
        authService.requireAuthorization(Route.QUEUE, Action.WRITE);
        Appointment appointment = appointmentService.findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (findByAppointmentId(appointment.getID()) != null) {
            throw new IllegalStateException("Appointment is already in the queue");
        }

        QueueEntry entry = new QueueEntry(nextToken(), appointment.getID(), appointment.getPatientID(),
                appointment.getDoctorID(), priority);
        appointmentService.checkIn(appointment.getID(), entry.getID());
        entries.add(entry);
        save();
        ActivityLog.getInstance().record("Patient checked in (" + entry.getTokenNumber() + ")");
        return entry;
    }

    public QueueEntry checkInWalkIn(String patientId, String doctorId, VisitType visitType, QueuePriority priority) {
        authService.requireAuthorization(Route.QUEUE, Action.WRITE);
        Appointment appointment = appointmentService.createInstantAppointment(patientId, doctorId, visitType);

        QueueEntry entry = new QueueEntry(nextToken(), appointment.getID(), appointment.getPatientID(),
                appointment.getDoctorID(), priority);
        appointmentService.linkQueueEntry(appointment.getID(), entry.getID());
        entries.add(entry);
        save();
        ActivityLog.getInstance().record("Walk-in checked in (" + entry.getTokenNumber() + ")");
        return entry;
    }

    public Consultation callNext(String doctorId) {
        authService.requireAuthorization(Route.QUEUE, Action.UPDATE);
        if (consultationService.getActiveConsultationByDoctor(doctorId) != null) {
            throw new IllegalStateException("Doctor already has an active consultation");
        }
        List<QueueEntry> waiting = getWaitingByDoctor(doctorId);
        if (waiting.isEmpty()) {
            throw new IllegalStateException("No waiting patients for doctor: " + doctorId);
        }

        QueueEntry next = waiting.get(0);
        Consultation consultation = consultationService.startConsultation(next.getAppointmentID());
        notifyObservers();
        return consultation;
    }

    public void skip(String entryId) {
        authService.requireAuthorization(Route.QUEUE, Action.UPDATE);
        QueueEntry entry = findById(entryId);
        if (entry == null) {
            throw new IllegalArgumentException("Queue entry not found: " + entryId);
        }

        appointmentService.markNoShow(entry.getAppointmentID());
        notifyObservers();
    }

    public void updatePriority(String entryId, QueuePriority priority) {
        authService.requireAuthorization(Route.QUEUE, Action.UPDATE);
        QueueEntry entry = findById(entryId);
        if (entry == null) {
            throw new IllegalArgumentException("Queue entry not found: " + entryId);
        }
        if (!isCheckedIn(entry)) {
            throw new IllegalStateException("Only waiting patients can change priority");
        }

        entry.setPriority(priority);
        save();
    }

    // --- Helpers ---

    private void save() {
        queueStore.save(entries);
        notifyObservers();
    }

    private boolean isCheckedIn(QueueEntry entry) {
        Appointment appointment = appointmentService.findById(entry.getAppointmentID());
        return appointment != null && appointment.getStatus() == AppointmentStatus.CHECKED_IN;
    }

    private String nextToken() {
        LocalDate today = LocalDate.now();
        long countToday = entries.stream()
                .filter(e -> e.getCheckedInAt().toLocalDate().equals(today))
                .count();
        return String.format("Q-%03d", countToday + 1);
    }
}
