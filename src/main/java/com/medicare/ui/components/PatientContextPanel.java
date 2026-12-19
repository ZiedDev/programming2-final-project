package com.medicare.ui.components;

import com.medicare.ui.core.ComponentLoader;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;

import java.util.List;

public class PatientContextPanel extends VBox {
    private static final String FXML_PATH = "fxml/components/patient_context_panel.fxml";

    @FXML private StackPane headerIconBox;
    @FXML private StackPane emptyIconBox;
    @FXML private VBox emptyStateBox;
    @FXML private VBox patientDetailsBox;
    @FXML private FlowPane allergyBadgesPane;
    @FXML private FlowPane chronicConditionBadgesPane;
    @FXML private Label medicalHistoryLabel;
    @FXML private VBox pastVisitsBox;

    // Setup
    public PatientContextPanel() {
        ComponentLoader.loadRoot(this, FXML_PATH);
        headerIconBox.getChildren().setAll(AppIcon.INFO.size(16).color(Color.web("#64748B")));
        emptyIconBox.getChildren().setAll(AppIcon.INFO.size(20).color(Color.web("#94A3B8")));
    }

    // Patient info
    public void showEmptyState() {
        emptyStateBox.setVisible(true);
        emptyStateBox.setManaged(true);
        patientDetailsBox.setVisible(false);
        patientDetailsBox.setManaged(false);
    }

    public void showPatient(
            List<String> allergies,
            List<String> chronicConditions,
            String medicalHistory) {
        emptyStateBox.setVisible(false);
        emptyStateBox.setManaged(false);
        patientDetailsBox.setVisible(true);
        patientDetailsBox.setManaged(true);

        setAllergies(allergies);
        setChronicConditions(chronicConditions);
        setMedicalHistory(medicalHistory);
    }

    public void setAllergies(List<String> allergies) {
        fillBadges(allergyBadgesPane, allergies, Accent.RED, "None recorded");
    }

    public void setChronicConditions(List<String> chronicConditions) {
        fillBadges(chronicConditionBadgesPane, chronicConditions, Accent.AMBER, "None recorded");
    }

    public void setMedicalHistory(String medicalHistory) {
        boolean hasHistory = medicalHistory != null && !medicalHistory.isBlank();
        medicalHistoryLabel.setText(hasHistory ? medicalHistory : "No medical history recorded.");
    }

    public void clearPastVisits() {
        pastVisitsBox.getChildren().clear();
    }

    public void addPastVisit(String dateAndDiagnosis, String prescriptionsSummary) {
        Label headerLabel = new Label(dateAndDiagnosis);
        headerLabel.getStyleClass().add("visit-card-title");
        headerLabel.setWrapText(true);

        Label prescriptionsLabel = mutedLabel(prescriptionsSummary);
        prescriptionsLabel.setWrapText(true);

        VBox visitCard = new VBox(2, headerLabel, prescriptionsLabel);
        visitCard.getStyleClass().add("visit-card");
        pastVisitsBox.getChildren().add(visitCard);
    }

    public void showNoPastVisits() {
        pastVisitsBox.getChildren().setAll(mutedLabel("No past visits recorded."));
    }

    // Helpers
    private void fillBadges(FlowPane targetPane, List<String> items, Accent accent, String emptyText) {
        targetPane.getChildren().clear();
        if (items == null || items.isEmpty()) {
            targetPane.getChildren().add(mutedLabel(emptyText));
            return;
        }
        for (String item : items) {
            Label badge = new Label(item);
            badge.getStyleClass().addAll("status-badge", "badge-" + accent.name().toLowerCase());
            targetPane.getChildren().add(badge);
        }
    }

    private Label mutedLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("muted-text");
        return label;
    }
}
