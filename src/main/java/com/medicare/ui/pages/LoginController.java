package com.medicare.ui.pages;

import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.PasswordField;
import javafx.scene.control.TextField;
import javafx.scene.layout.StackPane;
import javafx.scene.paint.Color;

public class LoginController extends PageController {
    @FXML private StackPane brandIconBox;
    @FXML private TextField usernameField;
    @FXML private PasswordField passwordField;
    @FXML private Label errorLabel;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);
        brandIconBox.getChildren().setAll(AppIcon.DOCTORS.size(26).color(Color.web("#0D9488")));
    }

    @Override
    public void onShow() {
        hideError();
        usernameField.setText("");
        passwordField.setText("");
    }

    @FXML
    private void handleLogin() {
        try {
            context.getAuthService().login(usernameField.getText(), passwordField.getText());
            context.navigate(Route.HOME);
        } catch (IllegalArgumentException | IllegalStateException e) {
            errorLabel.setText(e.getMessage());
            errorLabel.setVisible(true);
            errorLabel.setManaged(true);
        }
    }

    private void hideError() {
        errorLabel.setText("");
        errorLabel.setVisible(false);
        errorLabel.setManaged(false);
    }
}
