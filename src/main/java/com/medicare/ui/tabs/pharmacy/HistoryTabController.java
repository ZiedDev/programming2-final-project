package com.medicare.ui.tabs.pharmacy;

import com.medicare.Models.Pharmacy.DispenseRecord;
import com.medicare.Models.Pharmacy.Medication;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import javafx.fxml.FXML;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;

import java.time.format.DateTimeFormatter;
import java.util.List;

public class HistoryTabController extends PageController {
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");

    @FXML private TextField searchField;
    @FXML private TableView<DispenseRecord> historyTable;

    private List<DispenseRecord> allRecords = List.of();

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        // Show shortened IDs so UUIDs don't clip with ellipses while keeping full IDs searchable
        TableBuilder.create(historyTable)
                .column("Medication", this::medicationName).width(155)
                .column("Prescription ID", record -> shortId(record.getPrescriptionId())).width(125)
                .column("Quantity", record -> String.valueOf(record.getQuantityDispensed())).width(85)
                .column("Pharmacist ID", record -> shortId(record.getPharmacistId())).width(125)
                .column("Dispensed At", record -> record.getDispensedAt().format(DATE_TIME_FORMAT)).width(145)
                .scrollable();
    }

    @Override
    public void onShow() {
        allRecords = context.getPharmacyService().getDispenseRecords();
        applyFilters();
    }

    // Data & filters
    private void applyFilters() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();

        List<DispenseRecord> matches = allRecords.stream()
                .filter(record -> searchText.isEmpty()
                        || record.getId().toLowerCase().contains(searchText)
                        || record.getPrescriptionId().toLowerCase().contains(searchText)
                        || medicationName(record).toLowerCase().contains(searchText))
                .toList();

        historyTable.getItems().setAll(matches);
    }

    // Helpers
    private String medicationName(DispenseRecord record) {
        // Fall back to ID if the medication record is missing
        Medication medication = context.getPharmacyService().findMedicationById(record.getMedicationId());
        return medication != null ? medication.getName() : record.getMedicationId();
    }

    private static String shortId(String id) {
        if (id == null || id.isBlank()) return "—";
        return "#" + id.substring(0, Math.min(8, id.length())).toUpperCase();
    }
}
