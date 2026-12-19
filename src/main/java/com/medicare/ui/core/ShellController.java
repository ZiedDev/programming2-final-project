package com.medicare.ui.core;

import com.medicare.Models.Roles.Action;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.Sidebar;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Parent;
import javafx.scene.layout.StackPane;

import java.util.EnumMap;
import java.util.Map;

public class ShellController {
    @FXML private Sidebar sidebar;
    @FXML private StackPane contentArea;

    private AppContext context;
    private Route activeRoute;
    private final Map<Route, Parent> views = new EnumMap<>(Route.class);
    private final Map<Route, PageController> controllers = new EnumMap<>(Route.class);

    @FXML
    public void initialize() {
        this.context = new AppContext(this::navigate);
        sidebar.init(context);

        // Load all route pages once at startup so navigate() just swaps them
        for (Route route : Route.values()) {
            registerPage(route);
        }

        navigate(Route.LOGIN);
    }

    private void registerPage(Route route) {
        FXMLLoader loader = ComponentLoader.load(route.getFxmlPath());
        PageController controller = loader.getController();
        controller.onInit(context);

        views.put(route, loader.getRoot());
        controllers.put(route, controller);
    }

    private void navigate(Route route) {
        boolean isLogin = (route == Route.LOGIN);
        sidebar.setVisible(!isLogin);
        sidebar.setManaged(!isLogin);

        if (!isLogin) {
            User user = context.getAuthService().getCurrentUser();
            sidebar.applyPermissions(user);
            if (user != null) {
                sidebar.setUserInfo(user.getUsername(), user.getRole().getName());
            }

            // Guard against navigating directly to a route the user cannot read
            if (user != null && !user.getRole().hasPermission(route, Action.READ)) {
                route = Route.HOME;
            }
            sidebar.setActiveRoute(route);
        }

        if (activeRoute != null) {
            controllers.get(activeRoute).onHide();
        }
        activeRoute = route;
        contentArea.getChildren().setAll(views.get(route));
        controllers.get(route).onShow();
    }
}
