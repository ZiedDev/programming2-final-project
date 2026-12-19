package com.medicare.ui.components;

import com.medicare.ui.core.ComponentLoader;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.layout.VBox;

public class NextPatientCard extends VBox {
    private static final String FXML_PATH = "fxml/components/next_patient_card.fxml";

    @FXML private Label waitingCountLabel;
    @FXML private Label queueTokenLabel;
    @FXML private Label priorityBadge;
    @FXML private Label patientNameLabel;
    @FXML private Label visitInfoLabel;
    @FXML private Button skipButton;
    @FXML private Button callButton;

    public NextPatientCard() {
        ComponentLoader.loadRoot(this, FXML_PATH);
    }

    public void setActions(Runnable onSkip, Runnable onCall) {
        skipButton.setOnAction(event -> {
            if (onSkip != null) onSkip.run();
        });
        callButton.setOnAction(event -> {
            if (onCall != null) onCall.run();
        });
    }

    // Updates the waiting counter label above the card
    public void setWaitingCount(int waitingCount) {
        waitingCountLabel.setText(waitingCount + " waiting");
    }

    // Populates the next waiting patient card
    public void showPatient(
            String queueToken,
            String patientName,
            String visitInfo,
            String priorityLabel,
            Accent priorityColor) {
        queueTokenLabel.setText(queueToken);
        patientNameLabel.setText(patientName);
        visitInfoLabel.setText(visitInfo);

        priorityBadge.setText(priorityLabel);
        priorityBadge.setVisible(true);
        priorityBadge.setManaged(true);
        priorityBadge.getStyleClass().setAll("status-badge");
        if (priorityColor != null) {
            priorityBadge.getStyleClass().add("badge-" + priorityColor.name().toLowerCase());
        }
    }

    // Enables or disables both Skip and Call buttons
    public void setButtonsEnabled(boolean enabled) {
        skipButton.setDisable(!enabled);
        callButton.setDisable(!enabled);
    }

    // Shown when the queue has no waiting patients
    public void showEmptyState() {
        waitingCountLabel.setText("0 waiting");
        queueTokenLabel.setText("—");
        patientNameLabel.setText("No patients waiting");
        visitInfoLabel.setText("The queue is currently empty.");

        priorityBadge.setVisible(false);
        priorityBadge.setManaged(false);
        setButtonsEnabled(false);
    }
}
