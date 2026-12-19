package com.medicare.ui.tabs.pharmacy;

import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Pharmacy.PrescriptionStatus;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.ComboBox;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.List;

public class PrescriptionsTabController extends PageController {
    private static final String ALL_STATUS = "All";

    @FXML private TextField searchField;
    @FXML private ComboBox<String> statusFilter;
    @FXML private TableView<Prescription> prescriptionTable;

    private List<Prescription> allPrescriptions = List.of();

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: status filter and table columns
        statusFilter.getItems().setAll(ALL_STATUS);
        for (PrescriptionStatus status : PrescriptionStatus.values()) {
            statusFilter.getItems().add(status.toString());
        }
        statusFilter.setValue(ALL_STATUS);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());
        statusFilter.valueProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        TableBuilder.create(prescriptionTable)
                .column("Medication", this::medicationName).width(150)
                .column("Consultation", Prescription::getConsultationId).width(125)
                .column("Dispensed", prescription -> prescription.getQuantityDispensed() + " / " + prescription.getQuantityPrescribed()).width(95)
                .badge("Status",
                        prescription -> prescription.getStatus().toString(),
                        prescription -> statusAccent(prescription.getStatus())).width(150)
                .actions("Actions", List.of(
                        TableBuilder.button("Dispense", Accent.GREEN, this::openDispenseDialog)
                                .showIf(this::canActOn),
                        TableBuilder.button("Reject", Accent.RED, this::openRejectDialog)
                                .showIf(this::canActOn)))
                .width(170)
                .scrollable();
    }

    @Override
    public void onShow() {
        refreshPrescriptions();
    }

    // Dialog actions
    private void openDispenseDialog(Prescription prescription) {
        int remainingQuantity = prescription.getQuantityPrescribed() - prescription.getQuantityDispensed();

        FormBuilder.create("Dispense Prescription")
                .add(FormField.text("medication", "Medication").value(medicationName(prescription)).readOnly())
                .add(FormField.number("quantity", "Quantity (Remaining: " + remainingQuantity + ")").value(remainingQuantity).required())
                .submitText("Dispense")
                .onSubmit(values -> {
                    context.getPharmacyService().dispense(prescription.getId(), values.getInt("quantity"));
                    prescriptionTable.refresh();
                })
                .show(window());
    }

    private void openRejectDialog(Prescription prescription) {
        FormBuilder.create("Reject Prescription")
                .add(FormField.text("medication", "Medication").value(medicationName(prescription)).readOnly())
                .add(FormField.textarea("reason", "Rejection Reason").placeholder("Enter reason").required())
                .submitText("Reject")
                .onSubmit(values -> {
                    context.getPharmacyService().rejectPrescription(prescription.getId(), values.getString("reason"));
                    prescriptionTable.refresh();
                })
                .show(window());
    }

    // Data & filters
    private void refreshPrescriptions() {
        allPrescriptions = context.getPharmacyService().getPrescriptions();
        applyFilters();
    }

    private void applyFilters() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String selectedStatus = statusFilter.getValue();

        List<Prescription> matches = allPrescriptions.stream()
                .filter(prescription -> searchText.isEmpty()
                        || prescription.getId().toLowerCase().contains(searchText)
                        || prescription.getConsultationId().toLowerCase().contains(searchText)
                        || medicationName(prescription).toLowerCase().contains(searchText))
                .filter(prescription -> selectedStatus == null
                        || selectedStatus.equals(ALL_STATUS)
                        || prescription.getStatus().toString().equals(selectedStatus))
                .toList();

        prescriptionTable.getItems().setAll(matches);
    }

    // Helpers
    private String medicationName(Prescription prescription) {
        // Fall back to ID if the medication was removed from active lookups
        Medication medication = context.getPharmacyService().findMedicationById(prescription.getMedicationId());
        return medication != null ? medication.getName() : prescription.getMedicationId();
    }

    private Accent statusAccent(PrescriptionStatus status) {
        return switch (status) {
            case PENDING -> Accent.AMBER;
            case PARTIALLY_FULFILLED -> Accent.BLUE;
            case DISPENSED -> Accent.GREEN;
            case REJECTED -> Accent.RED;
        };
    }

    private boolean canActOn(Prescription prescription) {
        PrescriptionStatus status = prescription.getStatus();
        return status == PrescriptionStatus.PENDING || status == PrescriptionStatus.PARTIALLY_FULFILLED;
    }

    private Window window() {
        return prescriptionTable.getScene().getWindow();
    }
}
