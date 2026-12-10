package com.medicare.ui.pages;

import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;

public class LoginController extends PageController {
    @FXML private Button moveButton;
    @FXML private Label title;

    private int visited = 0;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        moveButton.setOnAction(e -> context.navigate(Route.HOME));
    }

    @Override
    public void onShow() {
        title.setText("Login, visited " + ++visited + " times"); ;
    }
}
