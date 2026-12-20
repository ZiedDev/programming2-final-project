package com.medicare.ui.pages;

import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.TabView;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.paint.Color;
import javafx.stage.Window;

public class PharmacyController extends PageController {
    private static final String TAB_INVENTORY = "inventory";
    private static final String TAB_PRESCRIPTIONS = "prescriptions";
    private static final String TAB_HISTORY = "history";

    @FXML private Button addMedicineButton;
    @FXML private TabView tabs;

    private String activeTabId = TAB_INVENTORY;
    private final Runnable refreshObserver = this::handlePharmacyChanged;

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        addMedicineButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));

        tabs.addTab(TAB_INVENTORY, "Inventory", "fxml/tabs/pharmacy/inventory_tab.fxml")
                .addTab(TAB_PRESCRIPTIONS, "Prescriptions", "fxml/tabs/pharmacy/prescriptions_tab.fxml")
                .addTab(TAB_HISTORY, "Dispense History", "fxml/tabs/pharmacy/history_tab.fxml")
                .onTabChanged(this::handleTabChanged)
                .init(context);
    }

    @Override
    public void onShow() {
        context.getPharmacyService().subscribe(refreshObserver);
        // Hide Prescriptions tab from read-only roles like Accountant
        boolean canManagePharmacy = hasPermission(Route.PHARMACY, Action.WRITE);
        tabs.setTabVisible(TAB_PRESCRIPTIONS, canManagePharmacy);
        updateAddButton();
        refreshPendingBadge();
        tabs.refreshActive();
    }

    @Override
    public void onHide() {
        context.getPharmacyService().unsubscribe(refreshObserver);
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

    // Helpers
    private void handleTabChanged(String tabId) {
        activeTabId = tabId;
        updateAddButton();
        refreshPendingBadge();
    }

    private void updateAddButton() {
        boolean show = TAB_INVENTORY.equals(activeTabId) && hasPermission(Route.PHARMACY, Action.WRITE);
        addMedicineButton.setVisible(show);
        addMedicineButton.setManaged(show);
    }

    private void handlePharmacyChanged() {
        refreshPendingBadge();
    }

    private void refreshPendingBadge() {
        // Skip during startup preload before login or when Prescriptions tab is hidden
        if (context.getAuthService().getCurrentUser() == null || !hasPermission(Route.PHARMACY, Action.WRITE)) {
            tabs.setBadge(TAB_PRESCRIPTIONS, 0);
            return;
        }
        int pendingCount = context.getPharmacyService().getPendingPrescriptions().size();
        tabs.setBadge(TAB_PRESCRIPTIONS, pendingCount);
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private Window window() {
        return tabs.getScene().getWindow();
    }
}
