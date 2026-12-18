package com.medicare.ui.pages;

import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;

public class LoginController extends PageController {
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @Override
    public void onShow() {
        errorLabel.setText("");
        usernameField.setText("");
        passwordField.setText("");
    }

    @FXML private void handleLogin() {
        try {
            context.getAuthService().login(usernameField.getText(), passwordField.getText());
            context.navigate(Route.HOME);
        } catch (IllegalArgumentException | IllegalStateException e) {
            errorLabel.setText(e.getMessage());
        }
    }
}
