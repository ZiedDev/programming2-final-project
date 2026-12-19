package com.medicare.ui.pages;

import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.ui.components.TabView;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.util.List;

public class PharmacyController extends PageController {
    @FXML private Button addMedicineButton;
    // TEMPORARY: Remove once prescriptions are created from Consultations
    @FXML private Button addPrescriptionButton;
    @FXML private TabView tabs;

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        addMedicineButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));
        // TEMPORARY: Remove with addPrescriptionButton
        addPrescriptionButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));

        tabs.addTab("inventory", "Inventory", "fxml/tabs/pharmacy/inventory_tab.fxml")
                .addTab("prescriptions", "Prescriptions", "fxml/tabs/pharmacy/prescriptions_tab.fxml")
                .addTab("history", "Dispense History", "fxml/tabs/pharmacy/history_tab.fxml")
                .onTabChanged(this::handleTabChanged)
                .init(context);
    }

    @Override
    public void onShow() {
        refreshPendingBadge();
        tabs.refreshActive();
    }

    // Dialog actions
    @FXML
    private void handleAddMedicine() {
        FormBuilder.create("Add Medication")
                .add(FormField.text("name", "Name").placeholder("e.g. Paracetamol 500mg").required())
                .add(FormField.text("category", "Category").placeholder("e.g. Analgesic").required())
                .add(FormField.number("stock", "Initial Stock").value(0).required())
                .add(FormField.number("reorder", "Reorder Level").value(10).required())
                .add(FormField.number("price", "Unit Price (EGP)").placeholder("0.00").required())
                .submitText("Add Medication")
                .onSubmit(values -> {
                    Medication medication = new Medication(
                            values.getString("name"),
                            values.getString("category"),
                            values.getInt("stock"),
                            values.getInt("reorder"),
                            values.getDouble("price")
                    );
                    context.getPharmacyService().addMedication(medication);
                    refreshPendingBadge();
                    tabs.refreshActive();
                })
                .show(window());
    }

    // TEMPORARY: Remove once prescriptions are created from Consultations
    @FXML
    private void handleAddPrescription() {
        List<Medication> activeMedications = context.getPharmacyService().getActiveMedications();
        List<String> medicationNames = activeMedications.stream()
                .map(Medication::getName)
                .toList();

        FormBuilder.create("Add Prescription")
                .add(FormField.text("consultationId", "Consultation ID").placeholder("Enter consultation ID").required())
                .add(FormField.choice("medication", "Medication", medicationNames)
                        .value(medicationNames.isEmpty() ? null : medicationNames.get(0))
                        .required())
                .add(FormField.text("dosage", "Dosage").placeholder("e.g. 500mg").required())
                .add(FormField.text("frequency", "Frequency").placeholder("e.g. Twice daily").required())
                .add(FormField.text("duration", "Duration").placeholder("e.g. 7 days").required())
                .add(FormField.number("quantity", "Quantity").placeholder("Enter quantity").required())
                .add(FormField.textarea("instructions", "Instructions").placeholder("Optional notes"))
                .submitText("Create Prescription")
                .onSubmit(values -> {
                    String selectedName = values.getString("medication");
                    Medication selectedMedication = activeMedications.stream()
                            .filter(medication -> medication.getName().equals(selectedName))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Medication not found: " + selectedName));

                    Prescription prescription = new Prescription(
                            values.getString("consultationId"),
                            selectedMedication.getMedicationID(),
                            values.getString("dosage"),
                            values.getString("frequency"),
                            values.getString("duration"),
                            values.getString("instructions"),
                            values.getInt("quantity")
                    );
                    context.getConsultationService().addPrescription(prescription);
                    refreshPendingBadge();
                    tabs.refreshActive();
                })
                .show(window());
    }

    // Helpers
    private void handleTabChanged(String tabId) {
        // Show the matching Add button in the header for the active tab
        boolean showAddMedicine = "inventory".equals(tabId);
        addMedicineButton.setVisible(showAddMedicine);
        addMedicineButton.setManaged(showAddMedicine);

        // TEMPORARY: Remove with addPrescriptionButton
        boolean showAddPrescription = "prescriptions".equals(tabId);
        addPrescriptionButton.setVisible(showAddPrescription);
        addPrescriptionButton.setManaged(showAddPrescription);

        refreshPendingBadge();
    }

    private void refreshPendingBadge() {
        // Skip during startup preload before login
        if (context.getAuthService().getCurrentUser() == null) return;

        // Count prescriptions that still need action (PENDING / PARTIALLY_FULFILLED)
        int pendingCount = context.getPharmacyService().getPendingPrescriptions().size();

        // Update the little number pill on the "Prescriptions" tab
        tabs.setBadge("prescriptions", pendingCount);
    }

    private Window window() {
        return tabs.getScene().getWindow();
    }
}
