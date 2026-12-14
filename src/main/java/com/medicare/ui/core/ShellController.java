package com.medicare.ui.core;

import com.medicare.Main;
import com.medicare.ui.components.SidebarController;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;

import java.io.IOException;
import java.util.EnumMap;
import java.util.Map;

public class ShellController {
    @FXML
    private VBox sidebar;
    @FXML
    private SidebarController sidebarController;
    @FXML
    private StackPane contentArea;

    private AppContext context;
    private final Map<Route, Parent> views = new EnumMap<>(Route.class);
    private final Map<Route, PageController> controllers = new EnumMap<>(Route.class);

    @FXML
    public void initialize() throws IOException {
        this.context = new AppContext(this::navigate);
        sidebarController.init(context);

        // Register pages here as their FXML files are created
        for (Route route : Route.values())
            registerPage(route);

        // starting route
        navigate(Route.LOGIN);
    }

    private void registerPage(Route route) throws IOException {
        FXMLLoader loader = new FXMLLoader(Main.class.getResource(route.getFxmlPath()));
        Parent view = loader.load();
        PageController controller = loader.getController();
        controller.onInit(context);

        views.put(route, view);
        controllers.put(route, controller);
    }

    private void navigate(Route route) {
        // sidebar stuff
        boolean isLogin = (route == Route.LOGIN);
        sidebar.setVisible(!isLogin);
        sidebar.setManaged(!isLogin);

        if (!isLogin) {
            sidebarController.setActiveRoute(route);
        }

        // navigation
        contentArea.getChildren().setAll(views.get(route));
        controllers.get(route).onShow();
    }
}
