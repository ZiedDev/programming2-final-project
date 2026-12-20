package com.medicare.ui.tabs.appointments;

import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VisitType;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.QueuePriority;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import javafx.scene.control.DatePicker;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.List;
import java.util.function.Supplier;

public final class AppointmentDialogs {
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy • HH:mm");

    private AppointmentDialogs() {}

    // --- Permissions & formatting ---

    public static boolean hasPermission(AppContext context, Route route, Action action) {
        User user = context.getAuthService().getCurrentUser();
        return user != null && user.getRole().hasPermission(route, action);
    }

    public static boolean canBook(AppContext context) {
        return hasPermission(context, Route.APPOINTMENTS, Action.WRITE);
    }

    public static boolean canUpdate(AppContext context) {
        return hasPermission(context, Route.APPOINTMENTS, Action.UPDATE);
    }

    public static boolean canCheckIn(AppContext context) {
        return hasPermission(context, Route.PATIENTS, Action.WRITE) && canUpdate(context);
    }

    public static boolean canReschedule(AppContext context, Appointment a) {
        return a.getStatus() == AppointmentStatus.BOOKED && canUpdate(context);
    }

    public static String resolvePatientName(AppContext context, String patientId) {
        Patient p = context.getPatientService().findById(patientId);
        return p != null ? p.getName() : patientId;
    }

    public static String resolveDoctorName(AppContext context, String doctorId) {
        Doctor d = context.getDoctorService().findById(doctorId);
        return d != null ? d.getName() : doctorId;
    }

    public static Accent statusAccent(AppointmentStatus status) {
        return switch (status) {
            case BOOKED -> Accent.BLUE;
            case CHECKED_IN -> Accent.TEAL;
            case IN_PROGRESS -> Accent.PURPLE;
            case COMPLETED -> Accent.GREEN;
            case CANCELLED -> Accent.RED;
            case NO_SHOW -> Accent.AMBER;
        };
    }

    // --- Dialogs ---

    public static void openBookDialog(AppContext context, Window owner) {
        List<Patient> patients = context.getPatientService().getActivePatients();
        List<Doctor> doctors = context.getDoctorService().getActiveDoctors();
        List<String> patientLabels = patients.stream().map(p -> p.getName() + " — " + p.getPhone()).toList();
        List<String> doctorLabels = doctors.stream().map(d -> d.getName() + " (" + d.getDepartmentName() + ")").toList();
        List<String> visitLabels = Arrays.stream(VisitType.values()).map(VisitType::toString).toList();

        FormField patientField = FormField.choice("patient", "Patient", patientLabels)
                .value(patientLabels.isEmpty() ? null : patientLabels.get(0)).required();
        FormField doctorField = FormField.choice("doctor", "Doctor", doctorLabels)
                .value(doctorLabels.isEmpty() ? null : doctorLabels.get(0)).required();
        FormField dateField = FormField.date("date", "Date").value(LocalDate.now()).required();
        FormField slotField = FormField.choice("slot", "Time Slot", List.of()).placeholder("No available slots").required();
        FormField visitField = FormField.singleChoice("visitType", "Visit Type", visitLabels)
                .value(VisitType.CONSULTATION.toString()).required();

        FormBuilder form = FormBuilder.create("Book Appointment")
                .add(patientField)
                .add(doctorField)
                .row(dateField, slotField)
                .add(visitField)
                .submitText("Book Appointment")
                .onSubmit(values -> {
                    Patient patient = patients.get(patientLabels.indexOf(values.getString("patient")));
                    Doctor doctor = doctors.get(doctorLabels.indexOf(values.getString("doctor")));
                    LocalDateTime dateTime = LocalDateTime.of(
                            values.getDate("date"), LocalTime.parse(values.getString("slot"), TIME_FORMAT));
                    VisitType visitType = parseEnum(VisitType.values(), values.getString("visitType"), VisitType.CONSULTATION);
                    context.getAppointmentService().bookAppointment(patient.getID(), doctor.getID(), dateTime, visitType);
                });

        PickerButton<String> doctorPicker = picker(doctorField);
        wireSlotPicker(context,
                () -> {
                    int idx = doctorLabels.indexOf(doctorPicker.getSelectedValue());
                    return idx >= 0 ? doctors.get(idx).getID() : null;
                },
                doctorPicker,
                (DatePicker) dateField.getControl(),
                picker(slotField));
        form.show(owner);
    }

    public static void openRescheduleDialog(AppContext context, Window owner, Appointment appointment) {
        if (appointment.getStatus() != AppointmentStatus.BOOKED) {
            throw new IllegalStateException("Only booked appointments can be rescheduled.");
        }
        LocalDate initialDate = appointment.getDateTime().toLocalDate();
        if (initialDate.isBefore(LocalDate.now())) {
            initialDate = LocalDate.now();
        }
        FormField dateField = FormField.date("date", "New Date").value(initialDate).required();
        FormField slotField = FormField.choice("slot", "New Time", List.of()).placeholder("No available slots").required();

        FormBuilder form = FormBuilder.create("Reschedule Appointment")
                .message(resolvePatientName(context, appointment.getPatientID())
                        + " • " + resolveDoctorName(context, appointment.getDoctorID())
                        + "\nCurrent: " + appointment.getDateTime().format(DATE_TIME_FORMAT))
                .row(dateField, slotField)
                .submitText("Reschedule")
                .onSubmit(values -> {
                    LocalDateTime next = LocalDateTime.of(
                            values.getDate("date"), LocalTime.parse(values.getString("slot"), TIME_FORMAT));
                    context.getAppointmentService().rescheduleAppointment(appointment.getID(), next);
                });

        wireSlotPicker(context, appointment::getDoctorID, null, (DatePicker) dateField.getControl(), picker(slotField));
        form.show(owner);
    }

    public static void openCheckInDialog(AppContext context, Window owner, Appointment appointment) {
        List<String> priorities = Arrays.stream(QueuePriority.values()).map(QueuePriority::toString).toList();
        FormBuilder.create("Check In Patient")
                .message(resolvePatientName(context, appointment.getPatientID())
                        + " • " + resolveDoctorName(context, appointment.getDoctorID())
                        + "\n" + appointment.getDateTime().format(DATE_TIME_FORMAT))
                .add(FormField.singleChoice("priority", "Queue Priority", priorities)
                        .value(QueuePriority.NORMAL.toString()).required())
                .submitText("Check In")
                .onSubmit(values -> context.getQueueService().checkInAppointment(
                        appointment.getID(),
                        parseEnum(QueuePriority.values(), values.getString("priority"), QueuePriority.NORMAL)))
                .show(owner);
    }

    public static void openCancelDialog(AppContext context, Window owner, Appointment appointment) {
        FormBuilder.create("Cancel Appointment")
                .message("Cancel " + resolvePatientName(context, appointment.getPatientID())
                        + "'s appointment with " + resolveDoctorName(context, appointment.getDoctorID())
                        + " on " + appointment.getDateTime().format(DATE_TIME_FORMAT) + "?")
                .submitText("Cancel Appointment")
                .onSubmit(values -> context.getAppointmentService().cancelAppointment(appointment.getID()))
                .show(owner);
    }

    public static void openNoShowDialog(AppContext context, Window owner, Appointment appointment) {
        FormBuilder.create("Mark as No Show")
                .message("Mark " + resolvePatientName(context, appointment.getPatientID())
                        + "'s appointment with " + resolveDoctorName(context, appointment.getDoctorID())
                        + " on " + appointment.getDateTime().format(DATE_TIME_FORMAT) + " as No Show?")
                .submitText("Mark No Show")
                .onSubmit(values -> context.getAppointmentService().markNoShow(appointment.getID()))
                .show(owner);
    }

    // --- Helpers ---

    @SuppressWarnings("unchecked")
    private static PickerButton<String> picker(FormField field) {
        return (PickerButton<String>) field.getControl();
    }

    private static void wireSlotPicker(
            AppContext context,
            Supplier<String> doctorIdSupplier,
            PickerButton<String> doctorPicker,
            DatePicker datePicker,
            PickerButton<String> slotPicker) {
        Runnable refresh = () -> {
            String doctorId = doctorIdSupplier.get();
            LocalDate date = datePicker.getValue();
            List<String> slots = (doctorId == null || date == null)
                    ? List.of()
                    : context.getAppointmentService().getAvailableSlots(doctorId, date).stream()
                            .map(dt -> dt.toLocalTime().format(TIME_FORMAT))
                            .toList();
            slotPicker.setOptions(slots, s -> s == null ? "" : s);
            slotPicker.setSelectedValue(slots.isEmpty() ? null : slots.get(0));
        };
        if (doctorPicker != null) {
            doctorPicker.setOnSelect(ignored -> refresh.run());
        }
        datePicker.valueProperty().addListener((obs, oldVal, newVal) -> refresh.run());
        refresh.run();
    }

    private static <E extends Enum<E>> E parseEnum(E[] values, String label, E fallback) {
        return Arrays.stream(values).filter(v -> v.toString().equals(label)).findFirst().orElse(fallback);
    }
}
