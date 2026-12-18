package com.medicare.ui.components;

import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.EnumMap;
import java.util.Map;

public class SidebarController {
    @FXML private VBox navContainer;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;

    private AppContext context;
    private final Map<Route, Button> navButtons = new EnumMap<>(Route.class);
    private static final Map<Route, AppIcon> ICONS = Map.of(Route.HOME, AppIcon.HOME, Route.PATIENTS, AppIcon.PATIENTS, Route.DOCTORS, AppIcon.DOCTORS, Route.USERS, AppIcon.USERS, Route.PHARMACY, AppIcon.PHARMACY);
    private Button activeButton;

    public void init(AppContext context) {
        this.context = context;

        for (Route route : Route.values()) {
            if (route == Route.LOGIN) continue;

            addNavButton(route);
        }
    }

    private void addNavButton(Route route) {
        Button button = new Button(
                route.getTitle(),
                ICONS.get(route).icon()
                        .color(Color.valueOf("ffffff"))
                        .size(16)
        );
        button.getStyleClass().add("nav-btn");
        button.setOnAction(event -> context.navigate(route));

        navButtons.put(route, button);
        navContainer.getChildren().add(button);
    }

    public void setActiveRoute(Route route) {
        if (activeButton != null) activeButton.getStyleClass().remove("nav-btn-active");

        activeButton = navButtons.get(route);
        activeButton.getStyleClass().add("nav-btn-active");
    }

    public void setUserInfo(String username, String roleLabel) {
        userNameLabel.setText(username);
        userRoleLabel.setText(roleLabel);
    }

    @FXML
    private void handleSignOut() {
        context.navigate(Route.LOGIN);
    }
}
