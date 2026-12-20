package com.medicare.ui.pages;

import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VisitType;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.QueueEntry;
import com.medicare.Models.Scheduling.QueuePriority;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.StatCard;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.animation.KeyFrame;
import javafx.animation.Timeline;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.time.Duration;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.function.Function;

public class QueueController extends PageController {
    private static final String ALL_DOCTORS = "All Doctors";
    private static final String ALL_PRIORITIES = "All Priorities";

    private record QueueRow(QueueEntry entry, String patientName, String doctorName, long waitMinutes) {}

    @FXML private Button addWalkInButton;
    @FXML private StatCard waitingCard;
    @FXML private StatCard inConsultationCard;
    @FXML private StatCard avgWaitCard;
    @FXML private TextField searchField;
    @FXML private PickerButton<String> doctorFilter;
    @FXML private PickerButton<String> priorityFilter;
    @FXML private TableView<QueueRow> queueTable;

    private List<QueueRow> allRows = List.of();
    private Timeline waitTimer;
    private final Runnable refreshObserver = this::refreshPage;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        addWalkInButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));

        waitingCard.configure("Waiting", AppIcon.CLOCK, Accent.AMBER, "0");
        inConsultationCard.configure("In Consultation", AppIcon.DOCTORS, Accent.TEAL, "0");
        avgWaitCard.configure("Avg. Wait", AppIcon.TIMER, Accent.PURPLE, "0");

        List<String> priorityOptions = new ArrayList<>();
        priorityOptions.add(ALL_PRIORITIES);
        for (QueuePriority priority : QueuePriority.values()) {
            priorityOptions.add(priority.toString());
        }
        priorityFilter.setOptions(priorityOptions, s -> s);
        priorityFilter.setSelectedValue(ALL_PRIORITIES);
        priorityFilter.setOnSelect(ignored -> applyFilters());

        doctorFilter.setPlaceholder(ALL_DOCTORS);
        doctorFilter.setOnSelect(ignored -> applyFilters());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        Label emptyLabel = new Label("No patients waiting in the queue");
        emptyLabel.getStyleClass().add("muted-text");
        queueTable.setPlaceholder(emptyLabel);

        TableBuilder.create(queueTable)
                .column("Token", r -> r.entry().getTokenNumber()).width(90)
                .column("Patient", QueueRow::patientName).width(160)
                .column("Doctor", QueueRow::doctorName).width(150)
                .badge("Priority",
                        r -> r.entry().getPriority().toString(),
                        r -> priorityAccent(r.entry().getPriority())).width(100)
                .column("Wait", r -> r.waitMinutes() + " min").width(85)
                .actions("Actions", List.of(
                        TableBuilder.<QueueRow>button("Call", Accent.TEAL, this::handleCall)
                                .showIf(r -> canUpdate() && context.getQueueService().canCall(r.entry().getID())),
                        TableBuilder.<QueueRow>button("Skip", Accent.RED, this::handleSkip)
                                .showIf(r -> canUpdate())))
                .width(155)
                .scrollable();

        waitTimer = new Timeline(new KeyFrame(javafx.util.Duration.minutes(1), e -> refreshTableAndCards()));
        waitTimer.setCycleCount(Timeline.INDEFINITE);
    }

    @Override
    public void onShow() {
        context.getQueueService().subscribe(refreshObserver);
        context.getAppointmentService().subscribe(refreshObserver);
        context.getConsultationService().subscribe(refreshObserver);
        context.getDoctorService().subscribe(refreshObserver);
        waitTimer.play();
        refreshPage();
    }

    @Override
    public void onHide() {
        context.getQueueService().unsubscribe(refreshObserver);
        context.getAppointmentService().unsubscribe(refreshObserver);
        context.getConsultationService().unsubscribe(refreshObserver);
        context.getDoctorService().unsubscribe(refreshObserver);
        waitTimer.stop();
    }

    @FXML
    private void handleAddWalkIn() {
        List<Patient> patients = context.getPatientService().getActivePatients();
        // Only show doctors whose working schedule covers right now
        List<Doctor> doctors = context.getDoctorService().getActiveDoctors().stream()
                .filter(this::isDoctorAvailableNow)
                .toList();
        if (doctors.isEmpty()) {
            showError("No Doctors Available", "No active doctors are currently within their working hours.");
            return;
        }
        List<String> patientNames = patients.stream().map(Patient::getName).toList();
        List<String> doctorNames = doctors.stream().map(Doctor::getName).toList();
        List<String> visitTypes = Arrays.stream(VisitType.values()).map(VisitType::toString).toList();
        List<String> priorities = Arrays.stream(QueuePriority.values()).map(QueuePriority::toString).toList();

        FormBuilder.create("Add Walk-In")
                .add(FormField.choice("patient", "Patient", patientNames)
                        .value(patientNames.isEmpty() ? null : patientNames.get(0))
                        .required())
                .add(FormField.choice("doctor", "Doctor", doctorNames)
                        .value(doctorNames.isEmpty() ? null : doctorNames.get(0))
                        .required())
                .add(FormField.singleChoice("visitType", "Visit Type", visitTypes)
                        .value(VisitType.CONSULTATION.toString())
                        .required())
                .add(FormField.singleChoice("priority", "Priority", priorities)
                        .value(QueuePriority.NORMAL.toString())
                        .required())
                .submitText("Add to Queue")
                .onSubmit(values -> {
                    Patient patient = findByName(patients, values.getString("patient"), Patient::getName, "Patient");
                    Doctor doctor = findByName(doctors, values.getString("doctor"), Doctor::getName, "Doctor");
                    VisitType visitType = parseEnum(VisitType.values(), values.getString("visitType"));
                    QueuePriority priority = parseEnum(QueuePriority.values(), values.getString("priority"));
                    context.getQueueService().checkInWalkIn(patient.getID(), doctor.getID(), visitType, priority);
                })
                .show(window());
    }

    private void handleCall(QueueRow row) {
        try {
            context.getQueueService().callNext(row.entry().getDoctorID());
        } catch (Exception e) {
            showError("Could not call patient", e.getMessage());
        }
    }

    private void handleSkip(QueueRow row) {
        QueueEntry entry = row.entry();
        FormBuilder.create("Skip Patient")
                .message("Mark \"" + row.patientName() + "\" (" + entry.getTokenNumber() + ") as No Show?")
                .submitText("Mark No Show")
                .onSubmit(values -> context.getQueueService().skip(entry.getID()))
                .show(window());
    }

    private void refreshPage() {
        if (context.getAuthService().getCurrentUser() == null) return;

        boolean canWrite = hasPermission(Route.QUEUE, Action.WRITE);
        addWalkInButton.setVisible(canWrite);
        addWalkInButton.setManaged(canWrite);

        String previousDoctor = doctorFilter.getSelectedValue();
        List<String> doctorOptions = new ArrayList<>();
        doctorOptions.add(ALL_DOCTORS);
        doctorOptions.addAll(context.getDoctorService().getActiveDoctors().stream().map(Doctor::getName).toList());
        doctorFilter.setOptions(doctorOptions, s -> s);
        doctorFilter.setSelectedValue(doctorOptions.contains(previousDoctor) ? previousDoctor : ALL_DOCTORS);

        refreshTableAndCards();
    }

    private void refreshTableAndCards() {
        if (context.getAuthService().getCurrentUser() == null) return;

        LocalDateTime now = LocalDateTime.now();
        List<QueueEntry> waiting = context.getQueueService().getWaitingQueue();
        allRows = waiting.stream()
                .map(entry -> new QueueRow(
                        entry,
                        patientName(entry.getPatientID()),
                        doctorName(entry.getDoctorID()),
                        Math.max(0, Duration.between(entry.getCheckedInAt(), now).toMinutes())))
                .toList();

        int inConsultationCount = context.getConsultationService().getActiveConsultations().size();
        long avgWait = allRows.isEmpty() ? 0 : Math.round(
                allRows.stream().mapToLong(QueueRow::waitMinutes).average().orElse(0));

        waitingCard.setData(String.valueOf(allRows.size()), "waiting", "Checked in now");
        inConsultationCard.setData(String.valueOf(inConsultationCount), "active", "With a doctor now");
        avgWaitCard.setData(String.valueOf(avgWait), "min", "Average wait time");

        applyFilters();
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String doctor = doctorFilter.getSelectedValue();
        String priority = priorityFilter.getSelectedValue();

        List<QueueRow> matches = allRows.stream()
                .filter(row -> query.isEmpty()
                        || row.entry().getTokenNumber().toLowerCase().contains(query)
                        || row.patientName().toLowerCase().contains(query))
                .filter(row -> doctor == null || doctor.equals(ALL_DOCTORS) || row.doctorName().equals(doctor))
                .filter(row -> priority == null || priority.equals(ALL_PRIORITIES)
                        || row.entry().getPriority().toString().equalsIgnoreCase(priority))
                .toList();

        queueTable.getItems().setAll(matches);
    }

    private boolean isDoctorAvailableNow(Doctor doctor) {
        WorkingSchedule schedule = doctor.getWorkingSchedule();
        if (schedule == null) return false;

        LocalDateTime now = LocalDateTime.now();
        LocalDateTime end = now.plus(schedule.getAppointmentDuration());
        return schedule.getWorkingDays().contains(now.getDayOfWeek())
                && !now.isBefore(now.toLocalDate().atTime(schedule.getStartTime()))
                && !end.isAfter(now.toLocalDate().atTime(schedule.getEndTime()));
    }

    private String patientName(String patientId) {
        Patient patient = context.getPatientService().findById(patientId);
        return patient != null ? patient.getName() : "Unknown Patient";
    }

    private String doctorName(String doctorId) {
        Doctor doctor = context.getDoctorService().findById(doctorId);
        return doctor != null ? doctor.getName() : "Unknown Doctor";
    }

    private boolean canUpdate() {
        return hasPermission(Route.QUEUE, Action.UPDATE);
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private static Accent priorityAccent(QueuePriority priority) {
        return switch (priority) {
            case URGENT -> Accent.RED;
            case HIGH -> Accent.AMBER;
            case NORMAL -> null;
        };
    }

    private static <T> T findByName(List<T> items, String name, Function<T, String> getName, String label) {
        return items.stream()
                .filter(item -> getName.apply(item).equals(name))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(label + " not found: " + name));
    }

    private static <E extends Enum<E>> E parseEnum(E[] values, String text) {
        return Arrays.stream(values)
                .filter(v -> v.toString().equals(text))
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException("Invalid value: " + text));
    }

    private void showError(String title, String message) {
        FormBuilder.create(title)
                .message(message != null ? message : "Something went wrong.")
                .submitText("OK")
                .show(window());
    }

    private Window window() {
        return queueTable.getScene().getWindow();
    }
}
