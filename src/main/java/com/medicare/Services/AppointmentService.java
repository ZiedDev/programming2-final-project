package com.medicare.Services;

import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VisitType;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Storage.DataStore;
import com.medicare.ui.core.Route;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;
import java.util.function.Predicate;

// TODO: unslop style
public class AppointmentService extends ObservableService {
    private final DataStore<Appointment> appointmentStore;
    private final List<Appointment> appointments;
    private final AuthService authService;
    private final PatientService patientService;
    private final DoctorService doctorService;

    public AppointmentService(AuthService authService, PatientService patientService, DoctorService doctorService) {
        this.appointmentStore = new DataStore<>("appointments");
        this.appointments = appointmentStore.load();
        this.authService = authService;
        this.patientService = patientService;
        this.doctorService = doctorService;
    }

    // --- Queries ---

    public List<Appointment> getAppointments() {
        // TODO: switch to Route.APPOINTMENTS once appointments.fxml exists
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        return Collections.unmodifiableList(appointments);
    }

    public Appointment findById(String id) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (id == null || id.isBlank()) {
            return null;
        }
        return appointments.stream()
                .filter(a -> id.equals(a.getID()))
                .findFirst()
                .orElse(null);
    }

    public List<Appointment> getAppointmentsByPatient(String patientId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (patientId == null || patientId.isBlank()) {
            return List.of();
        }
        return appointments.stream()
                .filter(a -> patientId.equals(a.getPatientID()))
                .toList();
    }

    public List<Appointment> getAppointmentsByDoctor(String doctorId) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (doctorId == null || doctorId.isBlank()) {
            return List.of();
        }
        return appointments.stream()
                .filter(a -> doctorId.equals(a.getDoctorID()))
                .toList();
    }

    public List<Appointment> getAppointmentsByDate(LocalDate date) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (date == null) {
            return List.of();
        }
        return appointments.stream()
                .filter(a -> a.getDateTime().toLocalDate().equals(date))
                .sorted(Comparator.comparing(Appointment::getDateTime))
                .toList();
    }

    public List<Appointment> getAppointmentsByDoctorAndDate(String doctorId, LocalDate date) {
        return getAppointmentsByDoctorAndDateRange(doctorId, date, date);
    }

    public List<Appointment> getAppointmentsByDoctorAndDateRange(String doctorId, LocalDate startDate, LocalDate endDate) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (doctorId == null || doctorId.isBlank() || startDate == null || endDate == null) {
            return List.of();
        }
        return appointments.stream()
                .filter(a -> doctorId.equals(a.getDoctorID()))
                .filter(a -> {
                    LocalDate day = a.getDateTime().toLocalDate();
                    return !day.isBefore(startDate) && !day.isAfter(endDate);
                })
                .sorted(Comparator.comparing(Appointment::getDateTime))
                .toList();
    }

    public List<Appointment> getAppointmentsByStatus(AppointmentStatus status) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        if (status == null) {
            return List.of();
        }
        return appointments.stream()
                .filter(a -> a.getStatus() == status)
                .toList();
    }

    public List<LocalDateTime> getAvailableSlots(String doctorId, LocalDate date) {
        authService.requireAuthorization(Route.PATIENTS, Action.READ);
        Doctor doctor = doctorService.findById(doctorId);
        if (date == null || doctor == null || !doctor.isActive() || doctor.getWorkingSchedule() == null) {
            return List.of();
        }
        WorkingSchedule schedule = doctor.getWorkingSchedule();
        if (!schedule.getWorkingDays().contains(date.getDayOfWeek())) {
            return List.of();
        }

        int minutes = durationMinutes(doctor);
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime closing = date.atTime(schedule.getEndTime());
        List<LocalDateTime> slots = new ArrayList<>();
        for (LocalDateTime slot = date.atTime(schedule.getStartTime());
                !slot.plusMinutes(minutes).isAfter(closing);
                slot = slot.plusMinutes(minutes)) {
            LocalDateTime slotEnd = slot.plusMinutes(minutes);
            if (!slot.isBefore(now) && !isOverlapping(a -> doctor.getID().equals(a.getDoctorID()), slot, slotEnd, null)) {
                slots.add(slot);
            }
        }
        return slots;
    }

    public List<Appointment> getOccupiedSlots(String doctorId, LocalDate date) {
        return getAppointmentsByDoctorAndDate(doctorId, date).stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED
                        && a.getStatus() != AppointmentStatus.NO_SHOW)
                .toList();
    }

    // --- Booking ---

    public Appointment bookAppointment(
            String patientId,
            String doctorId,
            LocalDateTime dateTime,
            VisitType visitType) {
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        requireVisitTypeAndTime(visitType, dateTime);
        Patient patient = requireActivePatient(patientId);
        Doctor doctor = requireActiveDoctor(doctorId);

        int minutes = durationMinutes(doctor);
        requireSlotFree(doctor, patient.getID(), dateTime, minutes, null);
        return create(patient, doctor, dateTime, minutes, visitType, AppointmentStatus.BOOKED);
    }

    public Appointment bookAppointmentByDepartment(
            String patientId,
            String departmentName,
            LocalDateTime dateTime,
            VisitType visitType) {
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        requireVisitTypeAndTime(visitType, dateTime);
        Patient patient = requireActivePatient(patientId);
        if (doctorService.findDepartmentByName(departmentName) == null) {
            throw new IllegalArgumentException("Department not found: " + departmentName);
        }

        for (Doctor doctor : doctorService.getDoctorsByDepartment(departmentName)) {
            if (!doctor.isActive() || doctor.getWorkingSchedule() == null) {
                continue;
            }
            int minutes = durationMinutes(doctor);
            LocalDateTime end = dateTime.plusMinutes(minutes);
            if (fitsSchedule(doctor.getWorkingSchedule(), dateTime, minutes)
                    && !isOverlapping(a -> doctor.getID().equals(a.getDoctorID()), dateTime, end, null)
                    && !isOverlapping(a -> patient.getID().equals(a.getPatientID()), dateTime, end, null)) {
                return create(patient, doctor, dateTime, minutes, visitType, AppointmentStatus.BOOKED);
            }
        }
        throw new IllegalStateException("No doctor available in " + departmentName + " at " + dateTime);
    }

    public Appointment createInstantAppointment(
            String patientId,
            String doctorId,
            VisitType visitType) {
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        if (visitType == null) {
            throw new IllegalArgumentException("Visit type cannot be null");
        }
        Patient patient = requireActivePatient(patientId);
        Doctor doctor = requireActiveDoctor(doctorId);

        LocalDateTime now = LocalDateTime.now();
        int minutes = durationMinutes(doctor);
        requireSlotFree(doctor, patient.getID(), now, minutes, null);
        return create(patient, doctor, now, minutes, visitType, AppointmentStatus.CHECKED_IN);
    }

    public void rescheduleAppointment(String appointmentId, LocalDateTime newDateTime) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        requireFutureTime(newDateTime);
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "reschedule", AppointmentStatus.BOOKED);

        Doctor doctor = requireActiveDoctor(appointment.getDoctorID());
        requireSlotFree(doctor, appointment.getPatientID(), newDateTime, appointment.getDurationMinutes(),
                appointment.getID());

        appointment.setDateTime(newDateTime);
        appointmentStore.save(appointments);
        notifyObservers();
    }

    // --- Status transitions ---

    public void checkIn(String appointmentId) {
        checkIn(appointmentId, null);
    }

    public void checkIn(String appointmentId, String queueEntryId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "check in", AppointmentStatus.BOOKED);

        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        if (queueEntryId != null && !queueEntryId.isBlank()) {
            appointment.setQueueEntryID(queueEntryId.trim());
        }
        appointmentStore.save(appointments);
        notifyObservers();
    }

    // For instant appointments: the queue entry only exists after the appointment is created.
    public void linkQueueEntry(String appointmentId, String queueEntryId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (queueEntryId == null || queueEntryId.isBlank()) {
            throw new IllegalArgumentException("Queue entry ID cannot be blank");
        }
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "link a queue entry to", AppointmentStatus.CHECKED_IN);

        appointment.setQueueEntryID(queueEntryId.trim());
        appointmentStore.save(appointments);
        notifyObservers();
    }

    public void markInProgress(String appointmentId, String consultationId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (consultationId == null || consultationId.isBlank()) {
            throw new IllegalArgumentException("Consultation ID cannot be blank");
        }
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "start", AppointmentStatus.CHECKED_IN);

        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        appointment.setConsultationID(consultationId.trim());
        appointmentStore.save(appointments);
        notifyObservers();
    }

    public void markCompleted(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "complete", AppointmentStatus.IN_PROGRESS);

        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointmentStore.save(appointments);
        notifyObservers();
    }

    public void cancelAppointment(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "cancel", AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN);

        appointment.setStatus(AppointmentStatus.CANCELLED);
        appointmentStore.save(appointments);
        notifyObservers();
    }

    public void markNoShow(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = requireAppointment(appointmentId);
        requireStatus(appointment, "mark as no-show", AppointmentStatus.BOOKED, AppointmentStatus.CHECKED_IN);

        appointment.setStatus(AppointmentStatus.NO_SHOW);
        appointmentStore.save(appointments);
        notifyObservers();
    }

    // --- Helpers ---

    private Appointment create(
            Patient patient,
            Doctor doctor,
            LocalDateTime dateTime,
            int minutes,
            VisitType visitType,
            AppointmentStatus status) {
        Appointment appointment = new Appointment(
                patient.getID(), doctor.getID(), doctor.getDepartmentName(),
                dateTime, minutes, visitType, status);
        appointments.add(appointment);
        appointmentStore.save(appointments);
        notifyObservers();
        return appointment;
    }

    private void requireVisitTypeAndTime(VisitType visitType, LocalDateTime dateTime) {
        if (visitType == null) {
            throw new IllegalArgumentException("Visit type cannot be null");
        }
        requireFutureTime(dateTime);
    }

    private void requireFutureTime(LocalDateTime dateTime) {
        if (dateTime == null || dateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time cannot be in the past");
        }
    }

    private Patient requireActivePatient(String patientId) {
        Patient patient = patientService.findById(patientId);
        if (patient == null || !patient.isActive()) {
            throw new IllegalArgumentException("Active patient not found: " + patientId);
        }
        return patient;
    }

    private Doctor requireActiveDoctor(String doctorId) {
        Doctor doctor = doctorService.findById(doctorId);
        if (doctor == null || !doctor.isActive()) {
            throw new IllegalArgumentException("Active doctor not found: " + doctorId);
        }
        if (doctor.getWorkingSchedule() == null) {
            throw new IllegalStateException("Doctor has no working schedule: " + doctorId);
        }
        return doctor;
    }

    private Appointment requireAppointment(String appointmentId) {
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        return appointment;
    }

    private void requireStatus(Appointment appointment, String action, AppointmentStatus... allowed) {
        for (AppointmentStatus status : allowed) {
            if (appointment.getStatus() == status) {
                return;
            }
        }
        throw new IllegalStateException("Cannot " + action + " appointment with status: " + appointment.getStatus());
    }

    private int durationMinutes(Doctor doctor) {
        return (int) doctor.getWorkingSchedule().getAppointmentDuration().toMinutes();
    }

    private boolean fitsSchedule(WorkingSchedule schedule, LocalDateTime start, int minutes) {
        LocalDateTime end = start.plusMinutes(minutes);
        return schedule.getWorkingDays().contains(start.getDayOfWeek())
                && !start.isBefore(start.toLocalDate().atTime(schedule.getStartTime()))
                && !end.isAfter(start.toLocalDate().atTime(schedule.getEndTime()));
    }

    private boolean isOverlapping(Predicate<Appointment> owner, LocalDateTime start, LocalDateTime end, String excludeId) {
        return appointments.stream()
                .filter(Appointment::isActive)
                .filter(a -> !a.getID().equals(excludeId))
                .filter(owner)
                .anyMatch(a -> a.getDateTime().isBefore(end) && a.getEndTime().isAfter(start));
    }

    private void requireSlotFree(Doctor doctor, String patientId, LocalDateTime start, int minutes, String excludeId) {
        if (!fitsSchedule(doctor.getWorkingSchedule(), start, minutes)) {
            throw new IllegalArgumentException("Appointment is outside the doctor's working hours");
        }
        LocalDateTime end = start.plusMinutes(minutes);
        if (isOverlapping(a -> doctor.getID().equals(a.getDoctorID()), start, end, excludeId)) {
            throw new IllegalStateException("Doctor already has an appointment at that time");
        }
        if (isOverlapping(a -> patientId.equals(a.getPatientID()), start, end, excludeId)) {
            throw new IllegalStateException("Patient already has an appointment at that time");
        }
    }
}
