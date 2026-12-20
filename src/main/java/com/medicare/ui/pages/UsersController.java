package com.medicare.ui.pages;

import com.medicare.Models.Roles.RoleFactory;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Users.User;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public class UsersController extends PageController {
    private static final String ALL_ROLES = "All Roles";
    private static final String ALL_STATUS = "All";

    @FXML private Button addUserButton;
    @FXML private TextField searchField;
    @FXML private PickerButton<String> roleFilter;
    @FXML private PickerButton<String> statusFilter;
    @FXML private TableView<User> usersTable;

    private List<User> allUsers = List.of();
    private final Runnable onShowObserver = this::onShow;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: icons, filters, and table columns
        addUserButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));

        statusFilter.setOptions(List.of(ALL_STATUS, "Active", "Inactive"), s -> s);
        statusFilter.setSelectedValue(ALL_STATUS);
        statusFilter.setOnSelect(ignored -> applyFilters());

        roleFilter.setPlaceholder(ALL_ROLES);
        roleFilter.setOnSelect(ignored -> applyFilters());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        TableBuilder.create(usersTable)
                .column("Username", this::formatUsername).width(150)
                .column("Role", user -> user.getRole().getName()).width(130)
                .badge("Status",
                        user -> user.isActive() ? "Active" : "Inactive",
                        user -> user.isActive() ? Accent.GREEN : Accent.RED).width(95)
                .actions("Actions", List.of(
                        TableBuilder.button("Edit", Accent.BLUE, this::openChangeRoleDialog),
                        TableBuilder.button("Password", Accent.AMBER, this::openResetPasswordDialog),
                        TableBuilder.toggleButton(
                                User::isActive,
                                "Deactivate", Accent.RED,
                                "Activate", Accent.GREEN,
                                this::openToggleActiveDialog)))
                .width(255)
                .scrollable();
    }

    @Override
    public void onShow() {
        context.getUserService().subscribe(onShowObserver);

        // Refresh role options and users on every visit or user change
        String previousRole = roleFilter.getSelectedValue();
        List<String> roleOptions = new ArrayList<>();
        roleOptions.add(ALL_ROLES);
        roleOptions.addAll(context.getUserService().getRoles());
        roleFilter.setOptions(roleOptions, s -> s);
        roleFilter.setSelectedValue(roleOptions.contains(previousRole) ? previousRole : ALL_ROLES);

        refreshUsers();
    }

    @Override
    public void onHide() {
        context.getUserService().unsubscribe(onShowObserver);
    }

    // Dialog actions
    @FXML
    private void handleAddUser() {
        List<String> roles = context.getUserService().getRoles();
        List<Doctor> unlinkedDoctors = getUnlinkedDoctors();

        String defaultRole = roles.isEmpty() ? null : roles.get(0);
        FormField doctorField = FormField.choice("doctor", "Link Doctor", buildDoctorOptions(unlinkedDoctors))
                .value("None");
        doctorField.setVisible("DOCTOR".equalsIgnoreCase(defaultRole));

        FormField roleField = FormField.choice("role", "Role", roles)
                .value(defaultRole)
                .required()
                .onChange(selectedRole -> doctorField.setVisible("DOCTOR".equalsIgnoreCase(selectedRole)));

        FormBuilder.create("Add User")
                .add(FormField.text("username", "Username").placeholder("Enter username").required())
                .add(FormField.password("password", "Password").placeholder("Enter password").required())
                .add(roleField)
                .add(doctorField)
                .submitText("Create User")
                .onSubmit(values -> {
                    String username = values.getString("username");
                    String roleName = values.getString("role");
                    String selectedDoctorName = values.getString("doctor");

                    context.getUserService().register(
                            username,
                            values.getString("password"),
                            RoleFactory.createRole(roleName)
                    );

                    User createdUser = context.getUserService().getUsers().stream()
                            .filter(u -> u.getUsername().equalsIgnoreCase(username))
                            .findFirst()
                            .orElse(null);
                    if (createdUser != null) {
                        linkDoctorIfSelected(roleName, selectedDoctorName, unlinkedDoctors, createdUser.getId());
                    }
                })
                .show(window());
    }

    private void openChangeRoleDialog(User user) {
        List<String> roles = context.getUserService().getRoles();
        String currentRole = user.getRole().getName().toUpperCase();
        Doctor linkedDoctor = context.getDoctorService().findByUserId(user.getId());

        List<Doctor> unlinkedDoctors = getUnlinkedDoctors();
        FormField doctorField = FormField.choice("doctor", "Link Doctor", buildDoctorOptions(unlinkedDoctors))
                .value("None");
        doctorField.setVisible(linkedDoctor == null && "DOCTOR".equalsIgnoreCase(currentRole));

        FormField roleField = FormField.choice("role", "Role", roles)
                .value(currentRole)
                .required()
                .onChange(selectedRole ->
                        doctorField.setVisible(linkedDoctor == null && "DOCTOR".equalsIgnoreCase(selectedRole)));

        FormBuilder.create("Edit User")
                .add(FormField.text("username", "Username").value(user.getUsername()).placeholder("Enter username").required())
                .add(roleField)
                .add(doctorField)
                .submitText("Update User")
                .onSubmit(values -> {
                    String roleName = values.getString("role");
                    context.getUserService().updateUsername(
                            user.getId(),
                            values.getString("username")
                    );
                    context.getUserService().updateRole(
                            user.getId(),
                            RoleFactory.createRole(roleName)
                    );
                    if (linkedDoctor == null) {
                        linkDoctorIfSelected(roleName, values.getString("doctor"), unlinkedDoctors, user.getId());
                    }
                })
                .show(window());
    }

    private void openResetPasswordDialog(User user) {
        FormBuilder.create("Reset Password")
                .add(FormField.text("username", "Username").value(user.getUsername()).readOnly())
                .add(FormField.password("password", "New Password").placeholder("Enter new password").required())
                .submitText("Update Password")
                .onSubmit(values -> {
                    context.getUserService().updatePassword(user.getId(), values.getString("password"));
                })
                .show(window());
    }

    private void openToggleActiveDialog(User user) {
        boolean deactivating = user.isActive();
        String action = deactivating ? "Deactivate" : "Activate";
        String msg = deactivating
                ? "Are you sure you want to deactivate \"" + user.getUsername() + "\"? They will no longer be able to sign in."
                : "Are you sure you want to reactivate \"" + user.getUsername() + "\"? They will be able to sign in again.";

        FormBuilder.create(action + " User")
                .message(msg)
                .submitText(action)
                .onSubmit(values -> {
                    // Block deactivating the currently logged-in account
                    User current = context.getAuthService().getCurrentUser();
                    if (deactivating && current != null && user.getId().equals(current.getId())) {
                        throw new IllegalStateException("You cannot deactivate your own account.");
                    }
                    if (deactivating) {
                        context.getUserService().deactivateUser(user.getId());
                    } else {
                        context.getUserService().activateUser(user.getId());
                    }
                })
                .show(window());
    }

    // Data & filters
    private void refreshUsers() {
        allUsers = context.getUserService().getUsers();
        applyFilters();
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String role = roleFilter.getSelectedValue();
        String status = statusFilter.getSelectedValue();

        List<User> matches = allUsers.stream()
                .filter(user -> query.isEmpty() || user.getUsername().toLowerCase().contains(query))
                .filter(user -> role == null || role.equals(ALL_ROLES) || user.getRole().getName().equalsIgnoreCase(role))
                .filter(user -> status == null || status.equals(ALL_STATUS)
                        || (status.equals("Active") && user.isActive())
                        || (status.equals("Inactive") && !user.isActive()))
                .toList();

        usersTable.getItems().setAll(matches);
    }

    private String formatUsername(User user) {
        User current = context.getAuthService().getCurrentUser();
        boolean isSelf = current != null && user.getId().equals(current.getId());
        return isSelf ? user.getUsername() + " (You)" : user.getUsername();
    }

    private List<Doctor> getUnlinkedDoctors() {
        return context.getDoctorService().getActiveDoctors().stream()
                .filter(doctor -> doctor.getUserID() == null || doctor.getUserID().isBlank())
                .toList();
    }

    private List<String> buildDoctorOptions(List<Doctor> unlinkedDoctors) {
        List<String> options = new ArrayList<>();
        options.add("None");
        for (Doctor doctor : unlinkedDoctors) {
            options.add(doctor.getName());
        }
        return options;
    }

    private void linkDoctorIfSelected(String roleName, String selectedDoctorName, List<Doctor> unlinkedDoctors, String userId) {
        if (!"DOCTOR".equalsIgnoreCase(roleName) || "None".equals(selectedDoctorName)) return;

        unlinkedDoctors.stream()
                .filter(d -> d.getName().equals(selectedDoctorName))
                .findFirst()
                .ifPresent(doctor -> context.getDoctorService().linkUser(doctor.getID(), userId));
    }

    private Window window() {
        return usersTable.getScene().getWindow();
    }
}
