package com.medicare.ui.tabs.doctors;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Department;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.List;
import java.util.function.Consumer;

public class DepartmentsTabController extends PageController {
    @FXML private TextField searchField;
    @FXML private TableView<Department> departmentsTable;
    @FXML private Label countLabel;

    private List<Department> allDepartments = List.of();
    private Consumer<String> onViewDoctors;

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        Label emptyLabel = new Label("No departments found.");
        emptyLabel.getStyleClass().add("muted-text");
        departmentsTable.setPlaceholder(emptyLabel);

        TableBuilder.create(departmentsTable)
                .column("Department", Department::getName).width(130)
                .column("Total Doctors", department -> formatDoctorCount(totalDoctors(department))).width(100)
                .column("Active Doctors", department -> activeDoctors(department) + " active").width(120)
                .badge("Status",
                        department -> department.isActive() ? "Active" : "Inactive",
                        department -> department.isActive() ? Accent.GREEN : Accent.RED).width(95)
                .actions("Actions", List.of(
                        TableBuilder.button("View Doctors", Accent.TEAL, this::handleViewDoctors),
                        TableBuilder.toggleButton(
                                Department::isActive,
                                "Deactivate", Accent.RED,
                                "Activate", Accent.GREEN,
                                this::openToggleActiveDialog)
                                .showIf(department -> department.isActive()
                                        ? hasPermission(Route.DOCTORS, Action.DELETE) && activeDoctors(department) == 0
                                        : hasPermission(Route.DOCTORS, Action.UPDATE))))
                .width(210)
                .scrollable();
    }

    @Override
    public void onShow() {
        allDepartments = context.getDoctorService().getDepartments();
        applyFilters();
    }

    public void setOnViewDoctors(Consumer<String> onViewDoctors) {
        this.onViewDoctors = onViewDoctors;
    }

    // Dialog & navigation actions
    private void handleViewDoctors(Department department) {
        if (onViewDoctors != null) {
            onViewDoctors.accept(department.getName());
        }
    }

    private void openToggleActiveDialog(Department department) {
        boolean deactivating = department.isActive();
        String action = deactivating ? "Deactivate" : "Activate";
        String message = deactivating
                ? "Deactivate department \"" + department.getName() + "\"? Existing records will be preserved."
                : "Reactivate department \"" + department.getName() + "\"?";

        FormBuilder.create(action + " Department")
                .message(message)
                .submitText(action)
                .onSubmit(values -> {
                    if (deactivating) {
                        context.getDoctorService().deleteDepartment(department.getName());
                    } else {
                        context.getDoctorService().activateDepartment(department.getName());
                    }
                })
                .show(window());
    }

    // Data & filters
    private void applyFilters() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        List<Department> matches = allDepartments.stream()
                .filter(department -> searchText.isEmpty()
                        || department.getName().toLowerCase().contains(searchText))
                .toList();

        departmentsTable.getItems().setAll(matches);
        countLabel.setText("Showing " + matches.size() + " of " + allDepartments.size() + " departments");
    }

    // Helpers
    private int totalDoctors(Department department) {
        return context.getDoctorService().getDoctorsByDepartment(department.getName()).size();
    }

    private int activeDoctors(Department department) {
        return (int) context.getDoctorService().getDoctorsByDepartment(department.getName()).stream()
                .filter(Doctor::isActive)
                .count();
    }

    private static String formatDoctorCount(int count) {
        return count + (count == 1 ? " doctor" : " doctors");
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private Window window() {
        return departmentsTable.getScene().getWindow();
    }
}
