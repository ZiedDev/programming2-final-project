package com.medicare.ui.pages;

import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TextField;
import javafx.scene.control.PasswordField;

public class LoginController extends PageController {
    @FXML
    private Button loginButton;
    @FXML
    private Label title;
    @FXML
    private TextField usernameField;
    @FXML
    private PasswordField passwordField;
    @FXML
    private Label errorLabel;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

    }

    @Override
    public void onShow() {
        errorLabel.setText("");
        usernameField.setText("");
        passwordField.setText("");
    }

    public void handleLogin() {
        String username = usernameField.getText();
        String password = passwordField.getText();

        if (username.isBlank() || password.isBlank()) {
            errorLabel.setText("Username and password cannot be blank.");
            return;
        }

        try {
            context.getAuthService().login(username, password);
            context.navigate(Route.HOME);
        } catch (IllegalArgumentException | IllegalStateException e) {
            errorLabel.setText(e.getMessage());
        }
    }
}
