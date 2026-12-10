package com.medicare.ui.core;

import com.medicare.ui.components.SidebarController;
import javafx.fxml.FXML;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.util.EnumMap;
import java.util.Map;

public class ShellController {
    @FXML private VBox sidebar;
    @FXML private SidebarController sidebarController;
    @FXML private StackPane contentArea;

    private AppContext context;
    private final Map<Route, Parent> views = new EnumMap<>(Route.class);
    private final Map<Route, PageController> controllers = new EnumMap<>(Route.class);

    @FXML
    public void initialize() {
        this.context = new AppContext(this::navigate);
        sidebarController.init(context);

        // Register pages here as their FXML files are created
        // example
        // registerPage(Route.Home);

        // starting route
        // navigate(Route.HOME);
    }

    private void navigate(Route route) {
        boolean isLogin = (route == Route.LOGIN);
        sidebar.setVisible(!isLogin);
        sidebar.setManaged(!isLogin);

        if (!isLogin) {
            sidebarController.setActiveRoute(route);
        }

        contentArea.getChildren().setAll(views.get(route));
        controllers.get(route).onShow();
    }
}
