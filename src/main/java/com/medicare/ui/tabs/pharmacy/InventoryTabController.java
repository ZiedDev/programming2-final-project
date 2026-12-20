package com.medicare.ui.tabs.pharmacy;

import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.StockStatus;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.stage.Window;

import java.util.ArrayList;
import java.util.List;

public class InventoryTabController extends PageController {
    private static final String ALL_CATEGORIES = "All Categories";
    private static final String ALL_STATUS = "All";

    @FXML private TextField searchField;
    @FXML private PickerButton<String> categoryFilter;
    @FXML private PickerButton<String> statusFilter;
    @FXML private TableView<Medication> medicineTable;

    private List<Medication> allMedications = List.of();

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        // One-time setup: filters and table columns
        List<String> statusOptions = new ArrayList<>();
        statusOptions.add(ALL_STATUS);
        for (StockStatus status : StockStatus.values()) {
            statusOptions.add(status.toString());
        }
        statusFilter.setOptions(statusOptions, s -> s);
        statusFilter.setSelectedValue(ALL_STATUS);
        statusFilter.setOnSelect(ignored -> applyFilters());

        categoryFilter.setPlaceholder(ALL_CATEGORIES);
        categoryFilter.setOnSelect(ignored -> applyFilters());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        TableBuilder.create(medicineTable)
                .column("Medication", Medication::getName).width(160)
                .column("Category", Medication::getCategory).width(125)
                .column("Stock", medication -> String.valueOf(medication.getStockQuantity())).width(75)
                .column("Reorder", medication -> String.valueOf(medication.getReorderLevel())).width(80)
                .column("Unit Price", medication -> String.format("%.2f EGP", medication.getUnitPrice())).width(100)
                .badge("Status",
                        medication -> medication.getStockStatus().toString(),
                        medication -> statusAccent(medication.getStockStatus())).width(105)
                .actions("Actions", List.of(
                        TableBuilder.<Medication>button("Edit", Accent.BLUE, this::openEditDialog)
                                .showIf(m -> hasPermission(Route.PHARMACY, Action.UPDATE)),
                        TableBuilder.<Medication>button("Restock", Accent.AMBER, this::openRestockDialog)
                                .showIf(m -> hasPermission(Route.PHARMACY, Action.UPDATE)),
                        TableBuilder.<Medication>button("Remove", Accent.RED, this::openRemoveDialog)
                                .showIf(m -> hasPermission(Route.PHARMACY, Action.DELETE))))
                .width(230)
                .scrollable();
    }

    @Override
    public void onShow() {
        refreshMedications();
    }

    // Dialog actions
    private void openEditDialog(Medication medication) {
        FormBuilder.create("Edit Medication")
                .add(FormField.text("name", "Name").value(medication.getName()).required())
                .add(FormField.text("category", "Category").value(medication.getCategory()).required())
                .add(FormField.number("reorder", "Reorder Level").value(medication.getReorderLevel()).required())
                .add(FormField.number("price", "Unit Price (EGP)").value(medication.getUnitPrice()).required())
                .submitText("Save Changes")
                .onSubmit(values -> {
                    context.getPharmacyService().updateMedication(
                            medication.getMedicationID(),
                            values.getString("name"),
                            values.getString("category"),
                            values.getInt("reorder"),
                            values.getDouble("price")
                    );
                    refreshMedications();
                })
                .show(window());
    }

    private void openRestockDialog(Medication medication) {
        FormBuilder.create("Restock Medication")
                .add(FormField.text("name", "Medication").value(medication.getName()).readOnly())
                .add(FormField.number("quantity", "Quantity to Add").placeholder("Enter amount").required())
                .submitText("Add Stock")
                .onSubmit(values -> {
                    context.getPharmacyService().addStock(medication.getMedicationID(), values.getInt("quantity"));
                    refreshMedications();
                })
                .show(window());
    }

    private void openRemoveDialog(Medication medication) {
        // PharmacyService.deleteMedication soft-deletes by marking inactive
        FormBuilder.create("Remove Medication")
                .message("Remove \"" + medication.getName() + "\" from active inventory? Past dispense records will be kept.")
                .submitText("Remove")
                .onSubmit(values -> {
                    context.getPharmacyService().deleteMedication(medication.getMedicationID());
                    refreshMedications();
                })
                .show(window());
    }

    // Data & filters
    private void refreshMedications() {
        allMedications = context.getPharmacyService().getActiveMedications();

        // Refresh categories and keep the previous selection when possible
        String previousCategory = categoryFilter.getSelectedValue();
        List<String> categoryOptions = new ArrayList<>();
        categoryOptions.add(ALL_CATEGORIES);
        categoryOptions.addAll(allMedications.stream()
                .map(Medication::getCategory)
                .filter(category -> category != null && !category.isBlank())
                .distinct()
                .sorted()
                .toList());
        categoryFilter.setOptions(categoryOptions, s -> s);
        categoryFilter.setSelectedValue(categoryOptions.contains(previousCategory) ? previousCategory : ALL_CATEGORIES);

        applyFilters();
    }

    private void applyFilters() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String selectedCategory = categoryFilter.getSelectedValue();
        String selectedStatus = statusFilter.getSelectedValue();

        List<Medication> matches = allMedications.stream()
                .filter(medication -> searchText.isEmpty()
                        || medication.getName().toLowerCase().contains(searchText)
                        || medication.getCategory().toLowerCase().contains(searchText)
                        || medication.getMedicationID().toLowerCase().contains(searchText))
                .filter(medication -> selectedCategory == null
                        || selectedCategory.equals(ALL_CATEGORIES)
                        || medication.getCategory().equalsIgnoreCase(selectedCategory))
                .filter(medication -> selectedStatus == null
                        || selectedStatus.equals(ALL_STATUS)
                        || medication.getStockStatus().toString().equals(selectedStatus))
                .toList();

        medicineTable.getItems().setAll(matches);
    }

    // Helpers
    private Accent statusAccent(StockStatus status) {
        return switch (status) {
            case IN_STOCK -> Accent.GREEN;
            case LOW_STOCK -> Accent.AMBER;
            case OUT_OF_STOCK -> Accent.RED;
        };
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private Window window() {
        return medicineTable.getScene().getWindow();
    }
}
