package com.medicare.ui.tabs.patients;

import com.medicare.Models.Billing.Invoice;
import com.medicare.Models.Billing.InvoiceState;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;

public class InvoicesTabController extends PageController implements PatientAwareTab {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    @FXML private Label deniedLabel;
    @FXML private TableView<Invoice> invoicesTable;

    private Supplier<Patient> patientSupplier;

    @Override
    public void setPatientSupplier(Supplier<Patient> patientSupplier) {
        this.patientSupplier = patientSupplier;
    }

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        Label emptyLabel = new Label("No invoices found for this patient.");
        emptyLabel.getStyleClass().add("muted-text");
        invoicesTable.setPlaceholder(emptyLabel);

        TableBuilder.create(invoicesTable)
                .column("Invoice ID", i -> "INV-" + i.getID().substring(0, Math.min(6, i.getID().length())).toUpperCase()).width(115)
                .column("Date", i -> i.getReleaseDate() == null ? "—" : i.getReleaseDate().format(DATE_FORMAT)).width(115)
                .column("Total", i -> String.format("%.2f EGP", i.getTotalAmount())).width(120)
                .column("Remaining", i -> String.format("%.2f EGP", context.getBillingService().getRemainingBalance(i.getID()))).width(120)
                .badge("State",
                        i -> i.getInvoiceState().toString(),
                        i -> stateAccent(i.getInvoiceState())).width(125)
                .scrollable();
    }

    @Override
    public void onShow() {
        Patient patient = patientSupplier == null ? null : patientSupplier.get();
        User current = context.getAuthService().getCurrentUser();
        if (patient == null || current == null) {
            return;
        }

        boolean canReadBilling = current.getRole().hasPermission(Route.BILLING, Action.READ);
        deniedLabel.setVisible(!canReadBilling);
        deniedLabel.setManaged(!canReadBilling);
        invoicesTable.setVisible(canReadBilling);
        invoicesTable.setManaged(canReadBilling);

        if (!canReadBilling) {
            invoicesTable.getItems().clear();
            return;
        }

        List<Invoice> invoices = context.getBillingService().getInvoicesByPatientId(patient.getID());
        invoicesTable.getItems().setAll(invoices);
    }

    private static Accent stateAccent(InvoiceState state) {
        return switch (state) {
            case PAID -> Accent.GREEN;
            case PARTIALLY_PAID -> Accent.AMBER;
            case UNPAID -> Accent.RED;
        };
    }
}
