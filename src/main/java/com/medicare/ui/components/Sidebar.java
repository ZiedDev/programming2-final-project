package com.medicare.ui.components;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Users.User;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.ComponentLoader;
import com.medicare.ui.core.Route;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.EnumMap;
import java.util.Map;

public class Sidebar extends VBox {
    private static final String FXML_PATH = "fxml/components/sidebar.fxml";

    @FXML private VBox navContainer;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;

    private AppContext context;
    private final Map<Route, Button> navButtons = new EnumMap<>(Route.class);
    private Button activeButton;

    public Sidebar() {
        ComponentLoader.loadRoot(this, FXML_PATH);
    }

    public void init(AppContext context) {
        this.context = context;

        for (Route route : Route.values()) {
            if (route == Route.LOGIN) continue; // LOGIN has no sidebar entry
            addNavButton(route);
        }

        context.getAuthService().subscribe(this::syncCurrentUser);
        context.getUserService().subscribe(this::syncCurrentUser);
    }

    private void syncCurrentUser() {
        User user = context.getAuthService().getCurrentUser();
        applyPermissions(user);
        if (user != null) {
            setUserInfo(user.getUsername(), user.getRole().getName());
        } else {
            setUserInfo("", "");
        }
    }

    private void addNavButton(Route route) {
        Button button = new Button(route.getTitle());
        if (route.getIcon() != null) {
            button.setGraphic(route.getIcon().size(16).color(Color.WHITE));
        }
        button.getStyleClass().add("nav-btn");
        button.setOnAction(event -> context.navigate(route));

        navButtons.put(route, button);
        navContainer.getChildren().add(button);
    }

    public void setActiveRoute(Route route) {
        if (activeButton != null) {
            activeButton.getStyleClass().remove("nav-btn-active");
        }

        activeButton = navButtons.get(route);
        if (activeButton != null) {
            activeButton.getStyleClass().add("nav-btn-active");
        }
    }

    // Shows only routes the current user has READ permission for
    public void applyPermissions(User user) {
        for (Map.Entry<Route, Button> entry : navButtons.entrySet()) {
            boolean allowed = user != null && user.getRole().hasPermission(entry.getKey(), Action.READ);
            entry.getValue().setVisible(allowed);
            entry.getValue().setManaged(allowed);
        }
    }

    public void setUserInfo(String username, String roleLabel) {
        userNameLabel.setText(username);
        userRoleLabel.setText(roleLabel);
    }

    @FXML
    private void handleSignOut() {
        context.getAuthService().logout();
        context.navigate(Route.LOGIN);
    }
}
