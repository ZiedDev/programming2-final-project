package com.medicare.ui.pages;

import com.medicare.Models.Roles.RoleFactory;
import com.medicare.Models.Users.User;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.util.List;

public class UsersController extends PageController {
    private static final String ALL_ROLES = "All Roles";
    private static final String ALL_STATUS = "All";

    @FXML private Button addUserButton;
    @FXML private TextField searchField;
    @FXML private ComboBox<String> roleFilter;
    @FXML private ComboBox<String> statusFilter;
    @FXML private TableView<User> usersTable;

    private List<User> allUsers = List.of();
    private final Runnable onShowObserver = this::onShow;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: icons, filters, and table columns
        addUserButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));

        statusFilter.getItems().setAll(ALL_STATUS, "Active", "Inactive");
        statusFilter.setValue(ALL_STATUS);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        roleFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());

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
        context.getAuthService().subscribe(onShowObserver);

        // Refresh role options and users on every visit or AuthService change
        String previousRole = roleFilter.getValue();
        roleFilter.getItems().setAll(ALL_ROLES);
        roleFilter.getItems().addAll(context.getAuthService().getRoles());
        roleFilter.setValue(roleFilter.getItems().contains(previousRole) ? previousRole : ALL_ROLES);

        refreshUsers();
    }

    @Override
    public void onHide() {
        context.getAuthService().unsubscribe(onShowObserver);
    }

    // Dialog actions
    @FXML
    private void handleAddUser() {
        List<String> roles = context.getAuthService().getRoles();

        FormBuilder.create("Add User")
                .add(FormField.text("username", "Username").placeholder("Enter username").required())
                .add(FormField.password("password", "Password").placeholder("Enter password").required())
                .add(FormField.choice("role", "Role", roles).value(roles.isEmpty() ? null : roles.get(0)).required())
                .submitText("Create User")
                .onSubmit(values -> {
                    context.getAuthService().register(
                            values.getString("username"),
                            values.getString("password"),
                            RoleFactory.createRole(values.getString("role"))
                    );
                })
                .show(window());
    }

    private void openChangeRoleDialog(User user) {
        List<String> roles = context.getAuthService().getRoles();

        FormBuilder.create("Edit User")
                .add(FormField.text("username", "Username").value(user.getUsername()).placeholder("Enter username").required())
                .add(FormField.choice("role", "Role", roles).value(user.getRole().getName().toUpperCase()).required())
                .submitText("Update User")
                .onSubmit(values -> {
                    context.getAuthService().updateUsername(
                            user.getId(),
                            values.getString("username")
                    );
                    context.getAuthService().updateRole(
                            user.getId(),
                            RoleFactory.createRole(values.getString("role"))
                    );
                })
                .show(window());
    }

    private void openResetPasswordDialog(User user) {
        FormBuilder.create("Reset Password")
                .add(FormField.text("username", "Username").value(user.getUsername()).readOnly())
                .add(FormField.password("password", "New Password").placeholder("Enter new password").required())
                .submitText("Update Password")
                .onSubmit(values -> {
                    context.getAuthService().updatePassword(user.getId(), values.getString("password"));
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
                        context.getAuthService().deactivateUser(user.getId());
                    } else {
                        context.getAuthService().activateUser(user.getId());
                    }
                })
                .show(window());
    }

    // Data & filters
    private void refreshUsers() {
        allUsers = context.getAuthService().getUsers();
        applyFilters();
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String role = roleFilter.getValue();
        String status = statusFilter.getValue();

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

    private Window window() {
        return usersTable.getScene().getWindow();
    }
}
