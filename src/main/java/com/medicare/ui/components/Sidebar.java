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
import java.util.LinkedHashMap;
import java.util.Map;

public class Sidebar extends VBox {
    private static final String FXML_PATH = "fxml/components/sidebar.fxml";

    @FXML private VBox navContainer;
    @FXML private Label userNameLabel;
    @FXML private Label userRoleLabel;

    private AppContext context;
    private final Map<Route, Button> navButtons = new EnumMap<>(Route.class);
    private final Map<String, Label> sectionLabels = new LinkedHashMap<>();
    private Button activeButton;

    public Sidebar() {
        ComponentLoader.loadRoot(this, FXML_PATH);
    }

    public void init(AppContext context) {
        this.context = context;

        String currentSection = "";
        for (Route route : Route.values()) {
            if (route == Route.LOGIN) continue; // LOGIN has no sidebar entry

            String section = route.getSection();
            if (!section.isEmpty() && !section.equals(currentSection)) {
                currentSection = section;
                Label sectionLabel = new Label(section);
                sectionLabel.getStyleClass().add("nav-section-label");
                sectionLabels.put(section, sectionLabel);
                navContainer.getChildren().add(sectionLabel);
            }
            addNavButton(route);
        }
    }

    private void addNavButton(Route route) {
        Button button = new Button(route.getTitle());
        if (route.getIcon() != null) {
            button.setGraphic(route.getIcon().size(16).color(Color.web("#94A3B8")));
            button.setGraphicTextGap(10);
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

        // Reset icon colors then highlight active button
        for (Map.Entry<Route, Button> entry : navButtons.entrySet()) {
            if (entry.getKey().getIcon() != null) {
                boolean isActive = entry.getKey() == route;
                entry.getValue().setGraphic(
                        entry.getKey().getIcon().size(16).color(isActive ? Color.WHITE : Color.web("#94A3B8")));
            }
        }

        activeButton = navButtons.get(route);
        if (activeButton != null) {
            activeButton.getStyleClass().add("nav-btn-active");
        }
    }

    // Shows only routes the current user has READ permission for (and hides empty sections)
    public void applyPermissions(User user) {
        Map<String, Boolean> sectionHasVisible = new LinkedHashMap<>();
        for (String section : sectionLabels.keySet()) {
            sectionHasVisible.put(section, false);
        }

        for (Map.Entry<Route, Button> entry : navButtons.entrySet()) {
            Route route = entry.getKey();
            boolean allowed = user != null && user.getRole().hasPermission(route, Action.READ);
            entry.getValue().setVisible(allowed);
            entry.getValue().setManaged(allowed);

            if (allowed && !route.getSection().isEmpty()) {
                sectionHasVisible.put(route.getSection(), true);
            }
        }

        for (Map.Entry<String, Label> entry : sectionLabels.entrySet()) {
            boolean show = Boolean.TRUE.equals(sectionHasVisible.get(entry.getKey()));
            entry.getValue().setVisible(show);
            entry.getValue().setManaged(show);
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
