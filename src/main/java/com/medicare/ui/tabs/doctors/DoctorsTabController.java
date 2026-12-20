package com.medicare.ui.tabs.doctors;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;

public class DoctorsTabController extends PageController {
    private static final String ALL_DEPARTMENTS = "All Departments";
    private static final String ALL_STATUS = "All";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("HH:mm");

    public static final List<String> DAY_LABELS = List.of("Sun", "Mon", "Tue", "Wed", "Thu", "Fri", "Sat");
    public static final List<String> DEFAULT_DAYS = List.of("Sun", "Mon", "Tue", "Wed", "Thu");
    public static final List<String> DURATION_OPTIONS = List.of("15m", "20m", "30m", "45m", "60m");
    public static final List<String> TIME_OPTIONS = buildTimeOptions();

    private static final List<DayOfWeek> WEEK_ORDER = List.of(
            DayOfWeek.SUNDAY, DayOfWeek.MONDAY, DayOfWeek.TUESDAY,
            DayOfWeek.WEDNESDAY, DayOfWeek.THURSDAY, DayOfWeek.FRIDAY, DayOfWeek.SATURDAY
    );

    @FXML private TextField searchField;
    @FXML private PickerButton<String> departmentFilter;
    @FXML private PickerButton<String> statusFilter;
    @FXML private TableView<Doctor> doctorsTable;
    @FXML private Label countLabel;

    private List<Doctor> allDoctors = List.of();

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        statusFilter.setOptions(List.of(ALL_STATUS, "Active", "Inactive"), s -> s);
        statusFilter.setSelectedValue(ALL_STATUS);
        statusFilter.setOnSelect(ignored -> applyFilters());

        departmentFilter.setPlaceholder(ALL_DEPARTMENTS);
        departmentFilter.setOnSelect(ignored -> applyFilters());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        Label emptyLabel = new Label("No doctors found.");
        emptyLabel.getStyleClass().add("muted-text");
        doctorsTable.setPlaceholder(emptyLabel);

        TableBuilder.create(doctorsTable)
                .column("Doctor", Doctor::getName).width(130)
                .column("Specialty", doctor -> safeText(doctor.getSpecialty())).width(130)
                .column("Department", Doctor::getDepartmentName).width(130)
                .column("Fee", doctor -> doctor.getConsultationFee() + " EGP").width(100)
                .column("Working Days", doctor -> formatDays(doctor.getWorkingSchedule())).width(155)
                .column("Working Time", doctor -> formatHours(doctor.getWorkingSchedule())).width(140)
                .badge("Status",
                        doctor -> doctor.isActive() ? "Active" : "Inactive",
                        doctor -> doctor.isActive() ? Accent.GREEN : Accent.RED).width(90)
                .actions("Actions", List.of(
                        TableBuilder.button("Edit", Accent.BLUE, this::openEditDialog)
                                .showIf(doctor -> hasPermission(Route.DOCTORS, Action.UPDATE)),
                        TableBuilder.toggleButton(
                                Doctor::isActive,
                                "Deactivate", Accent.RED,
                                "Activate", Accent.GREEN,
                                this::openToggleActiveDialog)
                                .showIf(doctor -> doctor.isActive()
                                        ? hasPermission(Route.DOCTORS, Action.DELETE)
                                        : hasPermission(Route.DOCTORS, Action.UPDATE))))
                .width(170)
                .scrollable();
    }

    @Override
    public void onShow() {
        refreshDoctors();
    }

    public void filterByDepartment(String departmentName) {
        departmentFilter.setSelectedValue(departmentName);
        applyFilters();
    }

    // Dialog actions
    private void openEditDialog(Doctor doctor) {
        List<String> departmentNames = context.getDoctorService().getDepartments().stream()
                .map(Department::getName)
                .toList();

        WorkingSchedule current = doctor.getWorkingSchedule();
        List<String> defaultDays = current == null
                ? DEFAULT_DAYS
                : WEEK_ORDER.stream()
                        .filter(current.getWorkingDays()::contains)
                        .map(DoctorsTabController::shortDayLabel)
                        .toList();
        String defaultStart = current == null ? "09:00" : current.getStartTime().format(TIME_FORMAT);
        String defaultEnd = current == null ? "17:00" : current.getEndTime().format(TIME_FORMAT);
        String defaultDuration = current == null ? "30m" : current.getAppointmentDuration().toMinutes() + "m";

        // DoctorService.updateDoctor only updates fee, schedule, department, and active state
        FormBuilder.create("Edit Doctor")
                .add(FormField.text("name", "Doctor").value(doctor.getName()).readOnly())
                .add(FormField.text("specialty", "Specialty").value(safeText(doctor.getSpecialty())).readOnly())
                .row(
                        FormField.choice("department", "Department", departmentNames)
                                .value(doctor.getDepartmentName())
                                .required(),
                        FormField.number("fee", "Consultation Fee (EGP)").value(doctor.getConsultationFee()).required()
                )
                .add(FormField.multiChoice("days", "Working Days", DAY_LABELS).value(defaultDays).required())
                .row(
                        FormField.choice("startTime", "Start Time", TIME_OPTIONS).value(defaultStart).required(),
                        FormField.choice("endTime", "End Time", TIME_OPTIONS).value(defaultEnd).required()
                )
                .add(FormField.singleChoice("duration", "Slot Duration", DURATION_OPTIONS).value(defaultDuration).required())
                .submitText("Save Changes")
                .onSubmit(values -> {
                    WorkingSchedule updated = parseSchedule(
                            values.getList("days"),
                            values.getString("startTime"),
                            values.getString("endTime"),
                            parseDurationMinutes(values.getString("duration"))
                    );
                    context.getDoctorService().updateDoctor(
                            doctor.getID(),
                            values.getInt("fee"),
                            updated,
                            values.getString("department"),
                            doctor.isActive()
                    );
                })
                .show(window());
    }

    private void openToggleActiveDialog(Doctor doctor) {
        boolean deactivating = doctor.isActive();
        String action = deactivating ? "Deactivate" : "Activate";
        String message = deactivating
                ? "Deactivate \"" + doctor.getName() + "\"? Existing appointments and history will be preserved."
                : "Reactivate \"" + doctor.getName() + "\" so they can be scheduled again?";

        FormBuilder.create(action + " Doctor")
                .message(message)
                .submitText(action)
                .onSubmit(values -> {
                    if (deactivating) {
                        context.getDoctorService().deleteDoctor(doctor.getID());
                    } else {
                        context.getDoctorService().updateDoctor(
                                doctor.getID(),
                                doctor.getConsultationFee(),
                                doctor.getWorkingSchedule(),
                                doctor.getDepartmentName(),
                                true
                        );
                    }
                })
                .show(window());
    }

    // Data & filters
    private void refreshDoctors() {
        allDoctors = context.getDoctorService().getDoctors();

        String previousDepartment = departmentFilter.getSelectedValue();
        List<String> departmentOptions = new ArrayList<>();
        departmentOptions.add(ALL_DEPARTMENTS);
        departmentOptions.addAll(context.getDoctorService().getDepartments().stream()
                .map(Department::getName)
                .toList());
        departmentFilter.setOptions(departmentOptions, s -> s);
        departmentFilter.setSelectedValue(
                departmentOptions.contains(previousDepartment) ? previousDepartment : ALL_DEPARTMENTS
        );

        applyFilters();
    }

    private void applyFilters() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String selectedDepartment = departmentFilter.getSelectedValue();
        String selectedStatus = statusFilter.getSelectedValue();

        List<Doctor> matches = allDoctors.stream()
                .filter(doctor -> searchText.isEmpty()
                        || doctor.getName().toLowerCase().contains(searchText)
                        || safeText(doctor.getSpecialty()).toLowerCase().contains(searchText)
                        || doctor.getID().toLowerCase().contains(searchText))
                .filter(doctor -> selectedDepartment == null
                        || selectedDepartment.equals(ALL_DEPARTMENTS)
                        || doctor.getDepartmentName().equalsIgnoreCase(selectedDepartment))
                .filter(doctor -> selectedStatus == null
                        || selectedStatus.equals(ALL_STATUS)
                        || (selectedStatus.equals("Active") && doctor.isActive())
                        || (selectedStatus.equals("Inactive") && !doctor.isActive()))
                .toList();

        doctorsTable.getItems().setAll(matches);
        countLabel.setText("Showing " + matches.size() + " of " + allDoctors.size() + " doctors");
    }

    // Schedule formatting & parsing
    public static WorkingSchedule parseSchedule(List<String> selectedDays, String rawStart, String rawEnd, int durationMinutes) {
        Set<DayOfWeek> days = EnumSet.noneOf(DayOfWeek.class);
        for (int i = 0; i < DAY_LABELS.size(); i++) {
            if (selectedDays.contains(DAY_LABELS.get(i))) {
                days.add(WEEK_ORDER.get(i));
            }
        }
        if (days.isEmpty()) {
            throw new IllegalArgumentException("Please select at least one working day.");
        }

        LocalTime startTime = parseTime(rawStart, "Start Time");
        LocalTime endTime = parseTime(rawEnd, "End Time");
        return new WorkingSchedule(days, startTime, endTime, Duration.ofMinutes(durationMinutes));
    }

    public static int parseDurationMinutes(String label) {
        return Integer.parseInt(label.replace("m", "").trim());
    }

    private static List<String> buildTimeOptions() {
        List<String> times = new ArrayList<>();
        for (int hour = 0; hour < 24; hour++) {
            times.add(String.format("%02d:00", hour));
            times.add(String.format("%02d:30", hour));
        }
        return List.copyOf(times);
    }

    private static LocalTime parseTime(String rawTime, String label) {
        try {
            return LocalTime.parse(rawTime.trim(), TIME_FORMAT);
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException(label + " must use HH:mm format (e.g. 09:00).");
        }
    }

    private static String formatDays(WorkingSchedule schedule) {
        if (schedule == null) return "Not set";
        return formatDaysSummary(schedule.getWorkingDays());
    }

    private static String formatHours(WorkingSchedule schedule) {
        if (schedule == null) return "Not set";
        return schedule.getStartTime().format(TIME_FORMAT)
                + "–" + schedule.getEndTime().format(TIME_FORMAT)
                + " (" + schedule.getAppointmentDuration().toMinutes() + "m)";
    }

    private static String formatDaysSummary(Set<DayOfWeek> days) {
        List<String> labels = WEEK_ORDER.stream()
                .filter(days::contains)
                .map(DoctorsTabController::shortDayLabel)
                .toList();
        if (labels.isEmpty()) return "No days";
        if (labels.size() <= 2) return String.join(", ", labels);

        // Collapse contiguous ranges like Sun..Thu into "Sun–Thu"
        int firstIndex = WEEK_ORDER.indexOf(WEEK_ORDER.stream().filter(days::contains).findFirst().orElseThrow());
        boolean contiguous = true;
        for (int i = 0; i < labels.size(); i++) {
            int expected = firstIndex + i;
            if (expected >= WEEK_ORDER.size() || !days.contains(WEEK_ORDER.get(expected))) {
                contiguous = false;
                break;
            }
        }
        return contiguous ? labels.get(0) + "–" + labels.get(labels.size() - 1) : String.join(", ", labels);
    }

    private static String shortDayLabel(DayOfWeek day) {
        String name = day.name();
        return name.charAt(0) + name.substring(1, 3).toLowerCase();
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private Window window() {
        return doctorsTable.getScene().getWindow();
    }
}
