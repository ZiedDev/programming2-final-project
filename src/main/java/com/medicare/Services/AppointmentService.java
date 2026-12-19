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

        int minutes = (int) schedule.getAppointmentDuration().toMinutes();
        LocalDateTime now = LocalDateTime.now();
        LocalDateTime closing = date.atTime(schedule.getEndTime());
        List<LocalDateTime> slots = new ArrayList<>();

        for (LocalDateTime slot = date.atTime(schedule.getStartTime());
                !slot.plusMinutes(minutes).isAfter(closing);
                slot = slot.plusMinutes(minutes)) {
            if (slot.isBefore(now)) {
                continue;
            }
            LocalDateTime slotEnd = slot.plusMinutes(minutes);
            if (!doctorBusy(doctor.getID(), slot, slotEnd, null)) {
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
        if (visitType == null) {
            throw new IllegalArgumentException("Visit type cannot be null");
        }
        if (dateTime == null || dateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time cannot be in the past");
        }
        Patient patient = requireActivePatient(patientId);
        Doctor doctor = requireActiveDoctor(doctorId);

        int minutes = (int) doctor.getWorkingSchedule().getAppointmentDuration().toMinutes();
        validateSlot(doctor, patient.getID(), dateTime, minutes, null);

        Appointment appointment = new Appointment(
                patient.getID(), doctor.getID(), doctor.getDepartmentName(),
                dateTime, minutes, visitType, AppointmentStatus.BOOKED);
        appointments.add(appointment);
        save();
        ActivityLog.getInstance().record("Appointment booked: " + patient.getName() + " with " + doctor.getName());
        return appointment;
    }

    public Appointment bookAppointmentByDepartment(
            String patientId,
            String departmentName,
            LocalDateTime dateTime,
            VisitType visitType) {
        authService.requireAuthorization(Route.PATIENTS, Action.WRITE);
        if (visitType == null) {
            throw new IllegalArgumentException("Visit type cannot be null");
        }
        if (dateTime == null || dateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time cannot be in the past");
        }
        Patient patient = requireActivePatient(patientId);
        if (doctorService.findDepartmentByName(departmentName) == null) {
            throw new IllegalArgumentException("Department not found: " + departmentName);
        }

        for (Doctor doctor : doctorService.getDoctorsByDepartment(departmentName)) {
            if (!doctor.isActive() || doctor.getWorkingSchedule() == null) {
                continue;
            }
            int minutes = (int) doctor.getWorkingSchedule().getAppointmentDuration().toMinutes();
            LocalDateTime end = dateTime.plusMinutes(minutes);
            if (fitsSchedule(doctor.getWorkingSchedule(), dateTime, minutes)
                    && !doctorBusy(doctor.getID(), dateTime, end, null)
                    && !patientBusy(patient.getID(), dateTime, end, null)) {
                Appointment appointment = new Appointment(
                        patient.getID(), doctor.getID(), doctor.getDepartmentName(),
                        dateTime, minutes, visitType, AppointmentStatus.BOOKED);
                appointments.add(appointment);
                save();
                ActivityLog.getInstance().record("Appointment booked: " + patient.getName() + " with " + doctor.getName());
                return appointment;
            }
        }
        throw new IllegalStateException("No doctor available in " + departmentName + " at " + dateTime);
    }

    // Walk-in used by QueueService: starts now and skips BOOKED.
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
        int minutes = (int) doctor.getWorkingSchedule().getAppointmentDuration().toMinutes();
        if (!fitsSchedule(doctor.getWorkingSchedule(), now, minutes)) {
            throw new IllegalArgumentException("Appointment is outside the doctor's working hours");
        }
        if (patientBusy(patient.getID(), now, now.plusMinutes(minutes), null)) {
            throw new IllegalStateException("Patient already has an appointment at that time");
        }

        Appointment appointment = new Appointment(
                patient.getID(), doctor.getID(), doctor.getDepartmentName(),
                now, minutes, visitType, AppointmentStatus.CHECKED_IN);
        appointments.add(appointment);
        save();
        return appointment;
    }

    public void rescheduleAppointment(String appointmentId, LocalDateTime newDateTime) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (newDateTime == null || newDateTime.isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment time cannot be in the past");
        }
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Only booked appointments can be rescheduled");
        }

        Doctor doctor = requireActiveDoctor(appointment.getDoctorID());
        validateSlot(doctor, appointment.getPatientID(), newDateTime, appointment.getDurationMinutes(), appointment.getID());

        appointment.setDateTime(newDateTime);
        save();
        ActivityLog.getInstance().record("Appointment rescheduled");
    }

    // --- Status transitions ---

    public void checkIn(String appointmentId) {
        checkIn(appointmentId, null);
    }

    public void checkIn(String appointmentId, String queueEntryId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Cannot check in appointment with status: " + appointment.getStatus());
        }

        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        if (queueEntryId != null && !queueEntryId.isBlank()) {
            appointment.setQueueEntryID(queueEntryId.trim());
        }
        save();
    }

    // For instant appointments: the queue entry is created after the appointment.
    public void linkQueueEntry(String appointmentId, String queueEntryId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (queueEntryId == null || queueEntryId.isBlank()) {
            throw new IllegalArgumentException("Queue entry ID cannot be blank");
        }
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Appointment must be checked in to link a queue entry");
        }

        appointment.setQueueEntryID(queueEntryId.trim());
        save();
    }

    public void markInProgress(String appointmentId, String consultationId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        if (consultationId == null || consultationId.isBlank()) {
            throw new IllegalArgumentException("Consultation ID cannot be blank");
        }
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (appointment.getStatus() != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Appointment must be checked in to start consultation");
        }

        appointment.setStatus(AppointmentStatus.IN_PROGRESS);
        appointment.setConsultationID(consultationId.trim());
        save();
    }

    public void markCompleted(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        if (appointment.getStatus() != AppointmentStatus.IN_PROGRESS) {
            throw new IllegalStateException("Only in-progress appointments can be completed");
        }

        appointment.setStatus(AppointmentStatus.COMPLETED);
        save();
    }

    public void cancelAppointment(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        AppointmentStatus status = appointment.getStatus();
        if (status != AppointmentStatus.BOOKED && status != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Cannot cancel appointment with status: " + status);
        }

        appointment.setStatus(AppointmentStatus.CANCELLED);
        save();
        ActivityLog.getInstance().record("Appointment cancelled");
    }

    public void markNoShow(String appointmentId) {
        authService.requireAuthorization(Route.PATIENTS, Action.UPDATE);
        Appointment appointment = findById(appointmentId);
        if (appointment == null) {
            throw new IllegalArgumentException("Appointment not found: " + appointmentId);
        }
        AppointmentStatus status = appointment.getStatus();
        if (status != AppointmentStatus.BOOKED && status != AppointmentStatus.CHECKED_IN) {
            throw new IllegalStateException("Cannot mark no-show for appointment with status: " + status);
        }

        appointment.setStatus(AppointmentStatus.NO_SHOW);
        save();
        ActivityLog.getInstance().record("Appointment marked no-show");
    }

    // --- Helpers ---

    private void save() {
        appointmentStore.save(appointments);
        notifyObservers();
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

    private boolean fitsSchedule(WorkingSchedule schedule, LocalDateTime start, int minutes) {
        LocalDateTime end = start.plusMinutes(minutes);
        return schedule.getWorkingDays().contains(start.getDayOfWeek())
                && !start.isBefore(start.toLocalDate().atTime(schedule.getStartTime()))
                && !end.isAfter(start.toLocalDate().atTime(schedule.getEndTime()));
    }

    private boolean doctorBusy(String doctorId, LocalDateTime start, LocalDateTime end, String excludeId) {
        return appointments.stream()
                .filter(Appointment::isActive)
                .filter(a -> !a.getID().equals(excludeId) && doctorId.equals(a.getDoctorID()))
                .anyMatch(a -> a.getDateTime().isBefore(end) && a.getEndTime().isAfter(start));
    }

    private boolean patientBusy(String patientId, LocalDateTime start, LocalDateTime end, String excludeId) {
        return appointments.stream()
                .filter(Appointment::isActive)
                .filter(a -> !a.getID().equals(excludeId) && patientId.equals(a.getPatientID()))
                .anyMatch(a -> a.getDateTime().isBefore(end) && a.getEndTime().isAfter(start));
    }

    private void validateSlot(Doctor doctor, String patientId, LocalDateTime start, int minutes, String excludeId) {
        if (!fitsSchedule(doctor.getWorkingSchedule(), start, minutes)) {
            throw new IllegalArgumentException("Appointment is outside the doctor's working hours");
        }
        LocalDateTime end = start.plusMinutes(minutes);
        if (doctorBusy(doctor.getID(), start, end, excludeId)) {
            throw new IllegalStateException("Doctor already has an appointment at that time");
        }
        if (patientBusy(patientId, start, end, excludeId)) {
            throw new IllegalStateException("Patient already has an appointment at that time");
        }
    }
}
