package com.medicare.ui.pages;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.WorkingSchedule;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.TabView;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.tabs.doctors.DepartmentsTabController;
import com.medicare.ui.tabs.doctors.DoctorsTabController;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.util.List;

public class DoctorsController extends PageController {
    private static final String TAB_DOCTORS = "doctors";
    private static final String TAB_DEPARTMENTS = "departments";

    @FXML private Button addDoctorButton;
    @FXML private Button addDepartmentButton;
    @FXML private TabView tabs;

    private String activeTabId = TAB_DOCTORS;
    private DoctorsTabController doctorsTab;
    private final Runnable refreshObserver = this::handleDataChanged;

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        addDoctorButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));
        addDepartmentButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));

        tabs.addTab(TAB_DOCTORS, "Doctors", "fxml/tabs/doctors/doctors_tab.fxml")
                .addTab(TAB_DEPARTMENTS, "Departments", "fxml/tabs/doctors/departments_tab.fxml")
                .onTabLoaded(controller -> {
                    if (controller instanceof DoctorsTabController tab) {
                        doctorsTab = tab;
                    } else if (controller instanceof DepartmentsTabController tab) {
                        tab.setOnViewDoctors(this::openDoctorsForDepartment);
                    }
                })
                .onTabChanged(tabId -> {
                    activeTabId = tabId;
                    updateHeaderButtons();
                })
                .init(context);
    }

    @Override
    public void onShow() {
        context.getDoctorService().subscribe(refreshObserver);
        updateHeaderButtons();
        refreshTabBadges();
        tabs.refreshActive();
    }

    @Override
    public void onHide() {
        context.getDoctorService().unsubscribe(refreshObserver);
    }

    // Dialog actions
    @FXML
    private void handleAddDoctor() {
        List<String> departmentNames = context.getDoctorService().getDepartments().stream()
                .map(Department::getName)
                .toList();

        FormBuilder.create("Add Doctor")
                .add(FormField.text("name", "Doctor Name").placeholder("e.g. Dr. Karim Mansour").required())
                .add(FormField.text("specialty", "Specialty").placeholder("e.g. Interventional Cardiology").required())
                .row(
                        FormField.choice("department", "Department", departmentNames)
                                .value(departmentNames.isEmpty() ? null : departmentNames.get(0))
                                .required(),
                        FormField.number("fee", "Consultation Fee (EGP)").placeholder("e.g. 450").required()
                )
                .add(FormField.multiChoice("days", "Working Days", DoctorsTabController.DAY_LABELS)
                        .value(DoctorsTabController.DEFAULT_DAYS)
                        .required())
                .row(
                        FormField.choice("startTime", "Start Time", DoctorsTabController.TIME_OPTIONS).value("09:00").required(),
                        FormField.choice("endTime", "End Time", DoctorsTabController.TIME_OPTIONS).value("17:00").required()
                )
                .add(FormField.singleChoice("duration", "Slot Duration", DoctorsTabController.DURATION_OPTIONS)
                        .value("30m")
                        .required())
                .submitText("Add Doctor")
                .onSubmit(values -> {
                    WorkingSchedule schedule = DoctorsTabController.parseSchedule(
                            values.getList("days"),
                            values.getString("startTime"),
                            values.getString("endTime"),
                            DoctorsTabController.parseDurationMinutes(values.getString("duration"))
                    );
                    Doctor doctor = new Doctor(
                            values.getString("name"),
                            values.getString("specialty"),
                            values.getString("department"),
                            schedule,
                            values.getInt("fee")
                    );
                    context.getDoctorService().addDoctor(doctor);
                })
                .show(window());
    }

    @FXML
    private void handleAddDepartment() {
        FormBuilder.create("Add Department")
                .add(FormField.text("name", "Department Name").placeholder("e.g. Dermatology").required())
                .submitText("Add Department")
                .onSubmit(values -> context.getDoctorService().addDepartment(new Department(values.getString("name"))))
                .show(window());
    }

    // Helpers
    private void openDoctorsForDepartment(String departmentName) {
        tabs.select(TAB_DOCTORS);
        if (doctorsTab != null) {
            doctorsTab.filterByDepartment(departmentName);
        }
    }

    private void handleDataChanged() {
        refreshTabBadges();
        tabs.refreshActive();
    }

    private void updateHeaderButtons() {
        boolean canCreate = hasPermission(Route.DOCTORS, Action.WRITE);
        boolean showAddDoctor = canCreate && TAB_DOCTORS.equals(activeTabId);
        boolean showAddDepartment = canCreate && TAB_DEPARTMENTS.equals(activeTabId);

        addDoctorButton.setVisible(showAddDoctor);
        addDoctorButton.setManaged(showAddDoctor);
        addDepartmentButton.setVisible(showAddDepartment);
        addDepartmentButton.setManaged(showAddDepartment);
    }

    private void refreshTabBadges() {
        // Skip during startup preload before login
        if (context.getAuthService().getCurrentUser() == null) return;
        tabs.setBadge(TAB_DOCTORS, context.getDoctorService().getDoctors().size());
        tabs.setBadge(TAB_DEPARTMENTS, context.getDoctorService().getDepartments().size());
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private Window window() {
        return tabs.getScene().getWindow();
    }
}
