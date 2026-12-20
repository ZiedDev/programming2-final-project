package com.medicare.ui.tabs.appointments;

import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.DatePicker;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class AllAppointmentsTabController extends PageController {
    private static final String ALL_STATUSES = "All Statuses";
    private static final String ALL_DEPARTMENTS = "All Departments";
    private static final String ALL_DOCTORS = "All Doctors";
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy • HH:mm");

    @FXML private TextField searchField;
    @FXML private DatePicker dateFilter;
    @FXML private Button clearDateButton;
    @FXML private PickerButton<String> departmentPicker;
    @FXML private PickerButton<Doctor> doctorPicker;
    @FXML private PickerButton<String> statusFilter;
    @FXML private TableView<Appointment> appointmentsTable;
    @FXML private Label countLabel;

    private List<Appointment> allAppointments = List.of();
    private String selectedDepartment; // null = All Departments
    private Doctor selectedDoctor;     // null = All Doctors

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);
        clearDateButton.setGraphic(AppIcon.DISMISS.size(14).color(Color.web("#64748B")));

        List<String> statusOptions = new ArrayList<>();
        statusOptions.add(ALL_STATUSES);
        for (AppointmentStatus status : AppointmentStatus.values()) {
            statusOptions.add(status.toString());
        }
        statusFilter.setOptions(statusOptions, s -> s);
        statusFilter.setSelectedValue(ALL_STATUSES);
        statusFilter.setOnSelect(ignored -> applyFilters());

        departmentPicker.setPlaceholder(ALL_DEPARTMENTS);
        departmentPicker.setOnSelect(dept -> {
            selectedDepartment = dept;
            refreshDoctorOptions();
            applyFilters();
        });

        doctorPicker.setPlaceholder(ALL_DOCTORS);
        doctorPicker.setOnSelect(doctor -> {
            selectedDoctor = doctor;
            applyFilters();
        });

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        dateFilter.valueProperty().addListener((obs, oldVal, newVal) -> {
            boolean hasDate = newVal != null;
            clearDateButton.setVisible(hasDate);
            clearDateButton.setManaged(hasDate);
            applyFilters();
        });

        Label empty = new Label("No appointments match your filters.");
        empty.getStyleClass().add("muted-text");
        appointmentsTable.setPlaceholder(empty);

        TableBuilder.create(appointmentsTable)
                .column("Date & Time", a -> a.getDateTime() == null ? "—" : a.getDateTime().format(DATE_TIME_FORMAT)).width(165)
                .column("Patient", a -> AppointmentDialogs.resolvePatientName(context, a.getPatientID())).width(135)
                .column("Doctor", a -> AppointmentDialogs.resolveDoctorName(context, a.getDoctorID())).width(150)
                .column("Department", Appointment::getDepartmentName).width(120)
                .badge("Status", a -> a.getStatus().toString(), a -> AppointmentDialogs.statusAccent(a.getStatus())).width(115)
                .actions("Actions", List.of(
                        TableBuilder.<Appointment>button("Check In", Accent.TEAL, a -> AppointmentDialogs.openCheckInDialog(context, window(), a))
                                .showIf(a -> a.getStatus() == AppointmentStatus.BOOKED && AppointmentDialogs.canCheckIn(context)),
                        TableBuilder.<Appointment>button("Reschedule", Accent.BLUE, a -> AppointmentDialogs.openRescheduleDialog(context, window(), a))
                                .showIf(a -> AppointmentDialogs.canReschedule(context, a)),
                        TableBuilder.<Appointment>button("No Show", Accent.AMBER, a -> AppointmentDialogs.openNoShowDialog(context, window(), a))
                                .showIf(a -> (a.getStatus() == AppointmentStatus.BOOKED || a.getStatus() == AppointmentStatus.CHECKED_IN)
                                        && AppointmentDialogs.canUpdate(context)),
                        TableBuilder.<Appointment>button("Cancel", Accent.RED, a -> AppointmentDialogs.openCancelDialog(context, window(), a))
                                .showIf(a -> (a.getStatus() == AppointmentStatus.BOOKED || a.getStatus() == AppointmentStatus.CHECKED_IN)
                                        && AppointmentDialogs.canUpdate(context))))
                .width(305)
                .scrollable();
    }

    @Override
    public void onShow() {
        if (context.getAuthService().getCurrentUser() == null) return;
        refreshFilterOptions();
        allAppointments = context.getAppointmentService().getAppointments();
        applyFilters();
    }

    @FXML
    private void handleClearDate() {
        dateFilter.setValue(null);
    }

    private void refreshFilterOptions() {
        List<String> depts = new ArrayList<>();
        depts.add(null);
        context.getDoctorService().getDepartments().stream().map(Department::getName).forEach(depts::add);
        departmentPicker.setOptions(depts, d -> d == null ? ALL_DEPARTMENTS : d);
        if (selectedDepartment != null && depts.stream().noneMatch(d -> selectedDepartment.equalsIgnoreCase(d))) {
            selectedDepartment = null;
        }
        departmentPicker.setSelectedValue(selectedDepartment);
        refreshDoctorOptions();
    }

    private void refreshDoctorOptions() {
        List<Doctor> doctors = new ArrayList<>();
        doctors.add(null);
        doctors.addAll(selectedDepartment == null
                ? context.getDoctorService().getDoctors()
                : context.getDoctorService().getDoctorsByDepartment(selectedDepartment));
        doctorPicker.setOptions(doctors, d -> d == null ? ALL_DOCTORS : d.getName());
        if (selectedDoctor != null && doctors.stream().noneMatch(d -> d != null && d.getID().equals(selectedDoctor.getID()))) {
            selectedDoctor = null;
        }
        doctorPicker.setSelectedValue(selectedDoctor);
    }

    private void applyFilters() {
        String search = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        LocalDate date = dateFilter.getValue();
        String status = statusFilter.getSelectedValue();

        List<Appointment> matches = allAppointments.stream()
                .filter(a -> date == null || (a.getDateTime() != null && a.getDateTime().toLocalDate().equals(date)))
                .filter(a -> selectedDepartment == null || selectedDepartment.equalsIgnoreCase(a.getDepartmentName()))
                .filter(a -> selectedDoctor == null || selectedDoctor.getID().equals(a.getDoctorID()))
                .filter(a -> status == null || status.equals(ALL_STATUSES) || a.getStatus().toString().equals(status))
                .filter(a -> search.isEmpty()
                        || a.getID().toLowerCase().contains(search)
                        || AppointmentDialogs.resolvePatientName(context, a.getPatientID()).toLowerCase().contains(search)
                        || AppointmentDialogs.resolveDoctorName(context, a.getDoctorID()).toLowerCase().contains(search))
                .sorted(Comparator.comparing(Appointment::getDateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        appointmentsTable.getItems().setAll(matches);
        countLabel.setText("Showing " + matches.size() + " of " + allAppointments.size() + " appointments");
    }

    private Window window() {
        return appointmentsTable.getScene().getWindow();
    }
}
