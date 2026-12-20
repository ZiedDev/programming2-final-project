package com.medicare.ui.pages;

import com.medicare.Models.Billing.Invoice;
import com.medicare.Models.Billing.InvoiceItem;
import com.medicare.Models.Billing.InvoiceState;
import com.medicare.Models.Billing.Payment;
import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.ProgressBar;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleButton;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.VBox;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

public class BillingController extends PageController {
    private static final String ALL_STATUSES = "All Statuses";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    // List view controls
    @FXML private VBox invoicesListView;
    @FXML private TextField searchField;
    @FXML private PickerButton<String> statusFilter;
    @FXML private TableView<Invoice> invoicesTable;
    @FXML private Label countLabel;

    // Detail view controls
    @FXML private VBox invoiceDetailView;
    @FXML private Label detailInvoiceIdLabel;
    @FXML private Label detailStatusBadge;
    @FXML private Label detailMetaLabel;
    @FXML private Button addItemButton;
    @FXML private TableView<InvoiceItem> lineItemsTable;
    @FXML private Label summaryTotalsLabel;
    @FXML private Label summaryRemainingLabel;
    @FXML private TableView<Payment> paymentHistoryTable;

    // Right payment panel controls
    @FXML private VBox recordPaymentCard;
    @FXML private Label paymentProgressLabel;
    @FXML private ProgressBar paymentProgressBar;
    @FXML private Label paymentRemainingLabel;
    @FXML private TextField paymentAmountField;
    @FXML private ToggleButton cashMethodButton;
    @FXML private ToggleButton cardMethodButton;
    @FXML private Label paymentErrorLabel;
    @FXML private Button recordPaymentButton;

    // Settled card controls
    @FXML private VBox paymentSettledCard;
    @FXML private Label settledSubtitleLabel;
    @FXML private Label settledProgressLabel;

    private List<Invoice> allInvoices = List.of();
    private Invoice selectedInvoice;
    private final ToggleGroup paymentMethodGroup = new ToggleGroup();
    private final Runnable refreshObserver = this::refreshData;

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        addItemButton.setGraphic(AppIcon.ADD.size(14));

        cashMethodButton.setToggleGroup(paymentMethodGroup);
        cardMethodButton.setToggleGroup(paymentMethodGroup);

        List<String> statusOptions = new ArrayList<>();
        statusOptions.add(ALL_STATUSES);
        for (InvoiceState state : InvoiceState.values()) {
            statusOptions.add(state.toString());
        }
        statusFilter.setOptions(statusOptions, s -> s);
        statusFilter.setSelectedValue(ALL_STATUSES);
        statusFilter.setOnSelect(ignored -> applyFilters());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        Label emptyLabel = new Label("No invoices found.");
        emptyLabel.getStyleClass().add("muted-text");
        invoicesTable.setPlaceholder(emptyLabel);

        setupTables();
    }

    private void setupTables() {
        TableBuilder.create(invoicesTable)
                .column("Invoice ID", invoice -> shortInvoiceId(invoice.getID())).width(105)
                .column("Patient", invoice -> patientName(invoice.getPatientID())).width(135)
                .column("Date", invoice -> formatDate(invoice.getReleaseDate())).width(105)
                .column("Total", invoice -> formatMoney(invoice.getTotalAmount())).width(105)
                .column("Paid", invoice -> formatMoney(paidAmount(invoice))).width(100)
                .column("Remaining", invoice -> formatMoney(remainingBalance(invoice))).width(105)
                .badge("Status",
                        invoice -> invoice.getInvoiceState().toString(),
                        invoice -> invoiceAccent(invoice.getInvoiceState())).width(120)
                .actions("Actions", List.of(
                        TableBuilder.button("Show", Accent.TEAL, this::openInvoiceDetail)))
                .width(85)
                .scrollable();

        TableBuilder.create(lineItemsTable)
                .column("Item / Service", InvoiceItem::getName).width(220)
                .column("Amount", item -> formatMoney(item.getPrice())).width(115)
                .scrollable();

        TableBuilder.create(paymentHistoryTable)
                .column("Date", payment -> formatDate(payment.getPaidAt())).width(110)
                .column("Method", Payment::getMethod).width(85)
                .column("Recorded By", payment -> userDisplayName(payment.getRecordedBy())).width(115)
                .column("Amount", payment -> formatMoney(payment.getAmount())).width(110)
                .scrollable();
    }

    @Override
    public void onShow() {
        context.getBillingService().subscribe(refreshObserver);
        showListView();
        refreshData();
    }

    @Override
    public void onHide() {
        context.getBillingService().unsubscribe(refreshObserver);
    }

    // View switching
    private void showListView() {
        selectedInvoice = null;
        setShown(invoiceDetailView, false);
        setShown(invoicesListView, true);
    }

    private void openInvoiceDetail(Invoice invoice) {
        selectedInvoice = invoice;
        paymentErrorLabel.setVisible(false);
        paymentErrorLabel.setManaged(false);
        setShown(invoicesListView, false);
        setShown(invoiceDetailView, true);
        refreshDetailView();
    }

    @FXML
    private void handleBackToList() {
        showListView();
    }

    // Dialog & payment actions
    @FXML
    private void handleAddItem() {
        if (selectedInvoice == null) return;

        FormBuilder.create("Add Line Item")
                .add(FormField.text("name", "Item / Service").placeholder("e.g. CBC Blood Test").required())
                .add(FormField.number("price", "Amount (EGP)").placeholder("e.g. 120").required())
                .submitText("Add Item")
                .onSubmit(values -> context.getBillingService().addInvoiceItem(
                        selectedInvoice.getID(),
                        new InvoiceItem(values.getString("name"), values.getDouble("price"))
                ))
                .show(window());
    }

    @FXML
    private void handleRecordPayment() {
        if (selectedInvoice == null) return;

        try {
            double amount = Double.parseDouble(paymentAmountField.getText().trim());
            String method = cardMethodButton.isSelected() ? "Card" : "Cash";
            context.getBillingService().recordPayment(selectedInvoice.getID(), amount, method);
            setShown(paymentErrorLabel, false);
        } catch (NumberFormatException e) {
            showPaymentError("Please enter a valid payment amount.");
        } catch (Exception e) {
            showPaymentError(e.getMessage() != null ? e.getMessage() : "Could not record payment.");
        }
    }

    // Data & filters
    private void refreshData() {
        if (context.getAuthService().getCurrentUser() == null) return;

        allInvoices = context.getBillingService().getInvoices();
        applyFilters();

        if (selectedInvoice != null) {
            Invoice reloaded = context.getBillingService().findInvoiceById(selectedInvoice.getID());
            if (reloaded == null) {
                showListView();
            } else {
                selectedInvoice = reloaded;
                refreshDetailView();
            }
        }
    }

    private void applyFilters() {
        String searchText = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String selectedStatus = statusFilter.getSelectedValue();

        List<Invoice> matches = allInvoices.stream()
                .filter(invoice -> searchText.isEmpty()
                        || shortInvoiceId(invoice.getID()).toLowerCase().contains(searchText)
                        || invoice.getID().toLowerCase().contains(searchText)
                        || patientName(invoice.getPatientID()).toLowerCase().contains(searchText))
                .filter(invoice -> selectedStatus == null
                        || selectedStatus.equals(ALL_STATUSES)
                        || invoice.getInvoiceState().toString().equals(selectedStatus))
                .toList();

        invoicesTable.getItems().setAll(matches);
        countLabel.setText("Showing " + matches.size() + " of " + allInvoices.size() + " invoices");
    }

    private void refreshDetailView() {
        if (selectedInvoice == null) return;

        boolean isPaid = selectedInvoice.getInvoiceState() == InvoiceState.PAID;
        double total = selectedInvoice.getTotalAmount();
        double paid = paidAmount(selectedInvoice);
        double remaining = remainingBalance(selectedInvoice);
        List<Payment> payments = context.getBillingService().getPaymentsByInvoiceId(selectedInvoice.getID());

        detailInvoiceIdLabel.setText("Invoice #" + shortInvoiceId(selectedInvoice.getID()));
        detailStatusBadge.setText(selectedInvoice.getInvoiceState().toString());
        detailStatusBadge.getStyleClass().setAll(
                "status-badge",
                "badge-" + invoiceAccent(selectedInvoice.getInvoiceState()).name().toLowerCase()
        );
        detailMetaLabel.setText(buildDetailMeta(selectedInvoice));

        setShown(addItemButton, !isPaid && hasPermission(Route.BILLING, Action.UPDATE));

        lineItemsTable.getItems().setAll(selectedInvoice.getInvoiceItems());
        paymentHistoryTable.getItems().setAll(payments);

        summaryTotalsLabel.setText("Total: " + formatMoney(total) + "  •  Paid: " + formatMoney(paid));
        summaryRemainingLabel.setText("Remaining: " + formatMoney(remaining));
        summaryRemainingLabel.setStyle(isPaid ? "-fx-text-fill: #15803D;" : "-fx-text-fill: #0F172A;");

        setShown(recordPaymentCard, !isPaid);
        setShown(paymentSettledCard, isPaid);

        if (isPaid) {
            String countWord = payments.size() == 1 ? "payment" : "payments";
            settledSubtitleLabel.setText(formatMoney(total) + " collected across " + payments.size() + " " + countWord);
            settledProgressLabel.setText(formatMoney(total) + " / " + formatMoney(total) + " paid");
        } else {
            double progress = total <= 0.0 ? 0.0 : Math.min(1.0, paid / total);
            paymentProgressBar.setProgress(progress);
            paymentProgressLabel.setText(formatMoney(paid) + " / " + formatMoney(total) + " paid");
            paymentRemainingLabel.setText(formatMoney(remaining) + " remaining");
            paymentAmountField.clear();
            setShown(recordPaymentButton, hasPermission(Route.BILLING, Action.WRITE));
        }
    }

    // Helpers
    private String buildDetailMeta(Invoice invoice) {
        Patient patient = context.getPatientService().findById(invoice.getPatientID());
        String patientText = patient == null
                ? "Unknown Patient"
                : patient.getName() + " (P-" + patient.getID().substring(0, Math.min(6, patient.getID().length())).toUpperCase() + ")";

        Consultation consultation = context.getConsultationService().findById(invoice.getConsultationID());
        Doctor doctor = consultation != null ? context.getDoctorService().findById(consultation.getDoctorID()) : null;
        String doctorText = doctor != null ? "  •  " + doctor.getName() : "";

        return patientText + "  •  Issued " + formatDate(invoice.getReleaseDate()) + doctorText;
    }

    private double paidAmount(Invoice invoice) {
        return context.getBillingService().getPaidAmount(invoice.getID());
    }

    private double remainingBalance(Invoice invoice) {
        return context.getBillingService().getRemainingBalance(invoice.getID());
    }

    private String patientName(String patientId) {
        Patient patient = context.getPatientService().findById(patientId);
        return patient != null ? patient.getName() : "Unknown Patient";
    }

    private String userDisplayName(String userId) {
        if (userId == null || userId.isBlank()) return "—";
        // Avoid querying Users list if caller lacks USERS READ permission
        if (!hasPermission(Route.USERS, Action.READ)) return "Staff";
        return context.getUserService().getUsers().stream()
                .filter(u -> userId.equals(u.getId()))
                .map(User::getUsername)
                .findFirst()
                .orElse("Staff");
    }

    private Accent invoiceAccent(InvoiceState state) {
        return switch (state) {
            case PAID -> Accent.GREEN;
            case PARTIALLY_PAID -> Accent.AMBER;
            case UNPAID -> Accent.RED;
        };
    }

    private void showPaymentError(String message) {
        paymentErrorLabel.setText(message);
        setShown(paymentErrorLabel, true);
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private static String shortInvoiceId(String uuid) {
        return "INV-" + uuid.substring(0, Math.min(4, uuid.length())).toUpperCase();
    }

    private static String formatDate(LocalDate date) {
        return date == null ? "—" : date.format(DATE_FORMAT);
    }

    private static String formatMoney(double amount) {
        return String.format("%,.2f EGP", amount);
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private Window window() {
        return invoicesTable.getScene().getWindow();
    }
}
