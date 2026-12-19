package com.medicare.ui.tabs.appointments;

import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.geometry.Pos;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.time.temporal.TemporalAdjusters;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public class WeeklyScheduleTabController extends PageController {
    private static final double HOUR_HEIGHT = 84.0;
    private static final DateTimeFormatter MONTH_DAY = DateTimeFormatter.ofPattern("MMM d");
    private static final DateTimeFormatter MONTH_DAY_YEAR = DateTimeFormatter.ofPattern("MMM d, yyyy");
    private static final DateTimeFormatter DAY_NAME = DateTimeFormatter.ofPattern("EEE");
    private static final DateTimeFormatter TIME_FMT = DateTimeFormatter.ofPattern("HH:mm");

    @FXML private PickerButton<String> departmentPicker;
    @FXML private PickerButton<Doctor> doctorPicker;
    @FXML private Button prevWeekButton;
    @FXML private Button nextWeekButton;
    @FXML private Label weekRangeLabel;
    @FXML private VBox scheduleContainer;

    private LocalDate weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY));
    private String selectedDepartment;
    private Doctor selectedDoctor;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);
        prevWeekButton.setGraphic(AppIcon.CHEVRON_LEFT.size(16).color(Color.web("#0F172A")));
        nextWeekButton.setGraphic(AppIcon.CHEVRON_RIGHT.size(16).color(Color.web("#0F172A")));

        departmentPicker.setPlaceholder("Select department");
        departmentPicker.setOnSelect(dept -> {
            selectedDepartment = dept;
            selectedDoctor = null;
            refreshDoctorOptions();
            renderSchedule();
        });

        doctorPicker.setPlaceholder("Select doctor");
        doctorPicker.setOnSelect(doctor -> {
            selectedDoctor = doctor;
            renderSchedule();
        });

        updateWeekLabel();
    }

    @Override
    public void onShow() {
        if (context.getAuthService().getCurrentUser() == null) return;
        refreshDepartmentOptions();
        renderSchedule();
    }

    @FXML private void handlePrevWeek() { weekStart = weekStart.minusWeeks(1); updateWeekLabel(); renderSchedule(); }
    @FXML private void handleToday()    { weekStart = LocalDate.now().with(TemporalAdjusters.previousOrSame(DayOfWeek.SUNDAY)); updateWeekLabel(); renderSchedule(); }
    @FXML private void handleNextWeek() { weekStart = weekStart.plusWeeks(1); updateWeekLabel(); renderSchedule(); }

    private void refreshDepartmentOptions() {
        List<String> depts = context.getDoctorService().getActiveDepartments().stream()
                .map(Department::getName).toList();
        departmentPicker.setOptions(depts, s -> s);
        if (selectedDepartment == null || depts.stream().noneMatch(selectedDepartment::equalsIgnoreCase)) {
            selectedDepartment = depts.isEmpty() ? null : depts.get(0);
        }
        departmentPicker.setSelectedValue(selectedDepartment);
        refreshDoctorOptions();
    }

    private void refreshDoctorOptions() {
        List<Doctor> doctors = selectedDepartment == null
                ? List.of()
                : context.getDoctorService().getDoctorsByDepartment(selectedDepartment).stream()
                        .filter(Doctor::isActive).toList();
        doctorPicker.setOptions(doctors, Doctor::getName);
        selectedDoctor = selectedDoctor == null ? null : doctors.stream()
                .filter(d -> d.getID().equals(selectedDoctor.getID())).findFirst().orElse(null);
        if (selectedDoctor == null && !doctors.isEmpty()) {
            selectedDoctor = doctors.get(0);
        }
        doctorPicker.setSelectedValue(selectedDoctor);
    }

    private void updateWeekLabel() {
        LocalDate end = weekStart.plusDays(6);
        String startText = weekStart.getYear() == end.getYear()
                ? weekStart.format(MONTH_DAY) : weekStart.format(MONTH_DAY_YEAR);
        weekRangeLabel.setText(startText + " – " + end.format(MONTH_DAY_YEAR));
    }

    private void renderSchedule() {
        scheduleContainer.getChildren().clear();
        if (selectedDoctor == null) {
            Label empty = new Label(selectedDepartment == null
                    ? "No active departments found."
                    : "No active doctors in " + selectedDepartment + ".");
            empty.getStyleClass().addAll("muted-text", "schedule-empty");
            scheduleContainer.getChildren().add(empty);
            return;
        }

        WorkingSchedule schedule = selectedDoctor.getWorkingSchedule();
        int startHour = schedule == null ? 9 : schedule.getStartTime().getHour();
        int endHour = schedule == null ? 17
                : schedule.getEndTime().getHour() + (schedule.getEndTime().getMinute() > 0 ? 1 : 0);
        if (endHour <= startHour) endHour = startHour + 8;

        double gridHeight = (endHour - startHour) * HOUR_HEIGHT;
        Map<LocalDate, List<Appointment>> byDate = context.getAppointmentService()
                .getAppointmentsByDoctorAndDateRange(selectedDoctor.getID(), weekStart, weekStart.plusDays(6))
                .stream()
                .filter(a -> a.getStatus() != AppointmentStatus.CANCELLED && a.getStatus() != AppointmentStatus.NO_SHOW)
                .collect(Collectors.groupingBy(a -> a.getDateTime().toLocalDate()));

        scheduleContainer.getChildren().addAll(
                buildHeaderRow(schedule),
                buildBodyRow(schedule, startHour, endHour, gridHeight, byDate));
    }

    private HBox buildHeaderRow(WorkingSchedule schedule) {
        HBox row = new HBox();
        row.getStyleClass().add("schedule-header-row");
        Region gutter = new Region();
        gutter.getStyleClass().add("schedule-gutter-header");
        row.getChildren().add(gutter);

        LocalDate today = LocalDate.now();
        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            boolean off = schedule == null || !schedule.getWorkingDays().contains(date.getDayOfWeek());
            HBox cell = new HBox(6);
            cell.setAlignment(Pos.CENTER);
            cell.getStyleClass().add("schedule-day-header");
            if (off) cell.getStyleClass().add("schedule-day-header-off");
            cell.setMinWidth(118);
            cell.setPrefWidth(0);
            HBox.setHgrow(cell, Priority.ALWAYS);

            if (date.equals(today)) {
                Label name = new Label(date.format(DAY_NAME));
                name.getStyleClass().add("schedule-day-name");
                Label num = new Label(String.valueOf(date.getDayOfMonth()));
                num.getStyleClass().add("week-today-circle");
                cell.getChildren().addAll(name, num);
            } else {
                Label label = new Label(date.format(DAY_NAME) + " " + date.getDayOfMonth());
                label.getStyleClass().add("schedule-day-name");
                if (off) label.getStyleClass().add("schedule-day-name-off");
                cell.getChildren().add(label);
            }
            if (off) {
                Label offPill = new Label("Off");
                offPill.getStyleClass().add("week-off-pill");
                cell.getChildren().add(offPill);
            }
            row.getChildren().add(cell);
        }
        return row;
    }

    private HBox buildBodyRow(
            WorkingSchedule schedule,
            int startHour,
            int endHour,
            double gridHeight,
            Map<LocalDate, List<Appointment>> byDate) {

        HBox row = new HBox();
        Pane gutter = new Pane();
        gutter.getStyleClass().add("schedule-gutter");
        gutter.setMinHeight(gridHeight);
        gutter.setPrefHeight(gridHeight);
        for (int h = 0; h < endHour - startHour; h++) {
            Label label = new Label(String.format("%02d:00", startHour + h));
            label.getStyleClass().add("schedule-hour-label");
            label.setPrefWidth(58);
            label.setLayoutY(h * HOUR_HEIGHT + (h == 0 ? 4 : -7));
            gutter.getChildren().add(label);
        }
        row.getChildren().add(gutter);

        for (int i = 0; i < 7; i++) {
            LocalDate date = weekStart.plusDays(i);
            boolean off = schedule == null || !schedule.getWorkingDays().contains(date.getDayOfWeek());
            Pane dayPane = new Pane();
            dayPane.getStyleClass().add("schedule-day-body");
            if (off) dayPane.getStyleClass().add("schedule-day-body-off");
            dayPane.setMinWidth(118);
            dayPane.setPrefWidth(0);
            dayPane.setMinHeight(gridHeight);
            dayPane.setPrefHeight(gridHeight);
            HBox.setHgrow(dayPane, Priority.ALWAYS);

            for (int h = 1; h < endHour - startHour; h++) {
                Region line = new Region();
                line.getStyleClass().add("schedule-hour-line");
                line.prefWidthProperty().bind(dayPane.widthProperty());
                line.setLayoutY(h * HOUR_HEIGHT);
                line.setPrefHeight(1);
                dayPane.getChildren().add(line);
            }

            List<Appointment> dayAppts = byDate.getOrDefault(date, List.of());
            if (off && dayAppts.isEmpty()) {
                Label offLabel = new Label("Off Duty");
                offLabel.getStyleClass().add("schedule-off-duty-label");
                offLabel.layoutXProperty().bind(dayPane.widthProperty().subtract(offLabel.widthProperty()).divide(2));
                offLabel.setLayoutY(gridHeight / 2 - 10);
                dayPane.getChildren().add(offLabel);
            }

            for (Appointment appt : dayAppts) {
                dayPane.getChildren().add(buildBlock(appt, startHour, dayPane));
            }
            row.getChildren().add(dayPane);
        }
        return row;
    }

    private VBox buildBlock(Appointment appt, int startHour, Pane dayPane) {
        double top = Duration.between(LocalTime.of(startHour, 0), appt.getDateTime().toLocalTime()).toMinutes()
                * (HOUR_HEIGHT / 60.0) + 2;
        double height = Math.max(24, appt.getDurationMinutes() * (HOUR_HEIGHT / 60.0) - 4);

        VBox block = new VBox(1);
        block.getStyleClass().addAll("appt-block", "appt-block-" + appt.getStatus().name().toLowerCase().replace('_', '-'));
        block.setLayoutX(4);
        block.setLayoutY(top);
        block.setMinHeight(height);
        block.setPrefHeight(height);
        block.setMaxHeight(height);
        block.prefWidthProperty().bind(dayPane.widthProperty().subtract(8));

        String patient = AppointmentDialogs.resolvePatientName(context, appt.getPatientID());
        String time = appt.getDateTime().toLocalTime().format(TIME_FMT);
        Label title = new Label(height < 36 ? time + " " + patient : patient);
        title.getStyleClass().add("appt-block-title");
        block.getChildren().add(title);
        if (height >= 36) {
            Label meta = new Label(time + " • " + appt.getStatus());
            meta.getStyleClass().add("appt-block-meta");
            block.getChildren().add(meta);
        }
        return block;
    }
}
