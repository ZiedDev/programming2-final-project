package com.medicare.ui.pages;

import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.PickerButton;
import com.medicare.ui.components.TabView;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.core.Route;
import com.medicare.ui.tabs.patients.PatientAwareTab;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.time.LocalDate;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Arrays;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

public class PatientsController extends PageController {
    private static final String ALL_STATUS = "All";
    private static final String TAB_MEDICAL = "medical";
    private static final String TAB_APPOINTMENTS = "appointments";
    private static final String TAB_INVOICES = "invoices";
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    // Directory view controls
    @FXML
    private VBox directoryView;
    @FXML
    private Button addPatientButton;
    @FXML
    private TextField searchField;
    @FXML
    private PickerButton<String> statusFilter;
    @FXML
    private TableView<Patient> patientsTable;
    @FXML
    private Label countLabel;

    // Detail view controls
    @FXML
    private VBox detailView;
    @FXML
    private Label detailNameLabel;
    @FXML
    private Label detailStatusBadge;
    @FXML
    private Label detailMetaPrimary;
    @FXML
    private Label detailMetaSecondary;
    @FXML
    private Button detailEditButton;
    @FXML
    private Button detailMedicalFileButton;
    @FXML
    private TabView detailTabs;

    private List<Patient> allPatients = List.of();
    private Patient selectedPatient;
    private String activeDetailTabId = TAB_MEDICAL;
    private final Runnable refreshObserver = this::refreshPatients;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        addPatientButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));
        detailEditButton.setGraphic(AppIcon.EDIT.size(14));

        statusFilter.setOptions(List.of(ALL_STATUS, "Active", "Inactive"), s -> s);
        statusFilter.setSelectedValue(ALL_STATUS);
        statusFilter.setOnSelect(ignored -> applyFilters());

        searchField.textProperty().addListener((obs, oldVal, newVal) -> applyFilters());

        Label emptyLabel = new Label("No patients found.");
        emptyLabel.getStyleClass().add("muted-text");
        patientsTable.setPlaceholder(emptyLabel);

        TableBuilder.create(patientsTable)
                .column("Patient ID", p -> shortId(p.getID())).width(95)
                .column("Patient Name", Patient::getName).width(145)
                .column("Phone", Patient::getPhone).width(120)
                .column("Age", this::formatAge).width(65)
                .column("Last Visit", this::formatLastVisit).width(95)
                .badge("Status",
                        p -> p.isActive() ? "Active" : "Inactive",
                        p -> p.isActive() ? Accent.GREEN : Accent.RED)
                .width(100)
                .actions("Actions", List.of(
                        TableBuilder.button("View", Accent.TEAL, this::openDetailView),
                        TableBuilder.button("Edit", Accent.BLUE, this::openEditDialog)
                                .showIf(p -> hasPermission(Route.PATIENTS, Action.UPDATE)),
                        TableBuilder.button("Medical File", Accent.PURPLE, this::openMedicalFileDialog)
                                .showIf(p -> hasPermission(Route.PATIENTS, Action.UPDATE)),
                        TableBuilder.button("Activate", Accent.GREEN, this::openActivateDialog)
                                .showIf(p -> !p.isActive() && hasPermission(Route.PATIENTS, Action.UPDATE)),
                        TableBuilder.button("Deactivate", Accent.RED, this::openDeactivateDialog)
                                .showIf(p -> p.isActive() && hasPermission(Route.PATIENTS, Action.DELETE))))
                .width(330)
                .scrollable();

        // Register onTabLoaded BEFORE init() because init() eagerly loads the first tab
        detailTabs.addTab(TAB_MEDICAL, "Medical History", "fxml/tabs/patients/medical_history_tab.fxml")
                .addTab(TAB_APPOINTMENTS, "Appointments", "fxml/tabs/patients/appointments_tab.fxml")
                .addTab(TAB_INVOICES, "Invoices", "fxml/tabs/patients/invoices_tab.fxml")
                .onTabLoaded(controller -> {
                    if (controller instanceof PatientAwareTab tab) {
                        tab.setPatientSupplier(() -> selectedPatient);
                    }
                })
                .onTabChanged(tabId -> activeDetailTabId = tabId)
                .init(context);
    }

    @Override
    public void onShow() {
        context.getPatientService().subscribe(refreshObserver);
        context.getAppointmentService().subscribe(refreshObserver);
        context.getConsultationService().subscribe(refreshObserver);
        context.getBillingService().subscribe(refreshObserver);

        boolean canCreate = hasPermission(Route.PATIENTS, Action.WRITE);
        addPatientButton.setVisible(canCreate);
        addPatientButton.setManaged(canCreate);

        boolean canUpdate = hasPermission(Route.PATIENTS, Action.UPDATE);
        detailEditButton.setVisible(canUpdate);
        detailEditButton.setManaged(canUpdate);
        detailMedicalFileButton.setVisible(canUpdate);
        detailMedicalFileButton.setManaged(canUpdate);

        applyTabPermissions();
        showDirectoryView();
        refreshPatients();
    }

    @Override
    public void onHide() {
        context.getPatientService().unsubscribe(refreshObserver);
        context.getAppointmentService().unsubscribe(refreshObserver);
        context.getConsultationService().unsubscribe(refreshObserver);
        context.getBillingService().unsubscribe(refreshObserver);
    }

    // View switching
    private void openDetailView(Patient patient) {
        selectedPatient = patient;
        directoryView.setVisible(false);
        directoryView.setManaged(false);
        detailView.setVisible(true);
        detailView.setManaged(true);

        updateDetailHeader();
        updateDetailBadges();

        String defaultTab = isRole("Accountant") ? TAB_INVOICES : TAB_MEDICAL;
        if (!defaultTab.equals(activeDetailTabId)) {
            detailTabs.select(defaultTab);
        } else {
            detailTabs.refreshActive();
        }
    }

    @FXML
    private void handleBackToDirectory() {
        showDirectoryView();
    }

    private void showDirectoryView() {
        selectedPatient = null;
        detailView.setVisible(false);
        detailView.setManaged(false);
        directoryView.setVisible(true);
        directoryView.setManaged(true);
    }

    private void updateDetailHeader() {
        if (selectedPatient == null)
            return;

        detailNameLabel.setText(selectedPatient.getName());
        detailStatusBadge.setText(selectedPatient.isActive() ? "Active" : "Inactive");
        detailStatusBadge.getStyleClass().setAll(
                "status-badge",
                selectedPatient.isActive() ? "badge-green" : "badge-red");

        String dobText = selectedPatient.getDob() == null
                ? "—"
                : formatAge(selectedPatient) + " (DOB: " + selectedPatient.getDob().format(DATE_FORMAT) + ")";
        detailMetaPrimary.setText("ID: " + shortId(selectedPatient.getID()) + "   •   " + dobText);

        String address = selectedPatient.getAddress().isBlank() ? "No address" : selectedPatient.getAddress();
        String emergency = selectedPatient.getEmergencyContact().isBlank() ? "None"
                : selectedPatient.getEmergencyContact();
        detailMetaSecondary.setText("Phone: " + selectedPatient.getPhone()
                + "   •   Address: " + address
                + "   •   Emergency: " + emergency);
    }

    private void updateDetailBadges() {
        if (selectedPatient == null)
            return;

        int appointmentCount = hasPermission(Route.APPOINTMENTS, Action.READ)
                ? context.getAppointmentService().getAppointmentsByPatient(selectedPatient.getID()).size()
                : 0;
        detailTabs.setBadge(TAB_APPOINTMENTS, appointmentCount);

        int invoiceCount = hasPermission(Route.BILLING, Action.READ)
                ? context.getBillingService().getInvoicesByPatientId(selectedPatient.getID()).size()
                : 0;
        detailTabs.setBadge(TAB_INVOICES, invoiceCount);
    }

    private void applyTabPermissions() {
        boolean isAccountant = isRole("Accountant");
        boolean isPharmacist = isRole("Pharmacist");

        detailTabs.setTabVisible(TAB_MEDICAL, !isAccountant);
        detailTabs.setTabVisible(TAB_APPOINTMENTS,
                !isAccountant && !isPharmacist && hasPermission(Route.APPOINTMENTS, Action.READ));
        detailTabs.setTabVisible(TAB_INVOICES,
                !isPharmacist && hasPermission(Route.BILLING, Action.READ));
    }

    private boolean isRole(String roleName) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().getName().equalsIgnoreCase(roleName);
    }

    // Dialog actions
    @FXML
    private void handleAddPatient() {
        FormBuilder.create("Add Patient")
                .add(FormField.text("name", "Full Name").placeholder("e.g. Mona Hassan").required())
                .add(FormField.text("phone", "Phone").placeholder("e.g. 0101-234-5678").required())
                .add(FormField.date("dob", "Date of Birth").required())
                .add(FormField.text("address", "Address").placeholder("Street, City").required())
                .add(FormField.text("emergencyContact", "Emergency Phone").placeholder("e.g. 0101-234-5678").required())
                .submitText("Register Patient")
                .onSubmit(values -> {
                    Patient patient = new Patient(
                            values.getString("name"),
                            values.getString("phone"),
                            values.getString("address"),
                            values.getDate("dob"),
                            values.getString("emergencyContact"));
                    context.getPatientService().registerPatient(patient);
                })
                .show(window());
    }

    @FXML
    private void handleDetailEdit() {
        if (selectedPatient != null) {
            openEditDialog(selectedPatient);
        }
    }

    @FXML
    private void handleDetailMedicalFile() {
        if (selectedPatient != null) {
            openMedicalFileDialog(selectedPatient);
        }
    }

    private void openEditDialog(Patient patient) {
        FormBuilder.create("Edit Patient")
                .add(FormField.text("id", "Patient ID").value(patient.getID()).readOnly())
                .add(FormField.text("name", "Full Name").value(patient.getName()).required())
                .add(FormField.text("phone", "Phone").value(patient.getPhone()).required())
                .add(FormField.date("dob", "Date of Birth").value(patient.getDob()).required())
                .add(FormField.text("address", "Address").value(patient.getAddress()).required())
                .add(FormField.text("emergencyContact", "Emergency Phone").value(patient.getEmergencyContact())
                        .placeholder("e.g. 0101-234-5678").required())
                .submitText("Save Changes")
                .onSubmit(values -> context.getPatientService().updatePatient(
                        patient.getID(),
                        values.getString("name"),
                        values.getString("phone"),
                        values.getString("address"),
                        values.getDate("dob"),
                        values.getString("emergencyContact")))
                .show(window());
    }

    private void openMedicalFileDialog(Patient patient) {
        MedicalFile file = context.getPatientService().getMedicalFile(patient.getID());
        String allergiesText = file == null ? "" : String.join(", ", file.getAllergies());
        String conditionsText = file == null ? "" : String.join(", ", file.getChronicConditions());
        String historyText = file == null ? "" : file.getMedicalHistory();

        FormBuilder.create("Medical File — " + patient.getName())
                .add(FormField.text("allergies", "Allergies (comma-separated)")
                        .value(allergiesText)
                        .placeholder("e.g. Penicillin, Peanuts"))
                .add(FormField.text("conditions", "Chronic Conditions (comma-separated)")
                        .value(conditionsText)
                        .placeholder("e.g. Hypertension, Asthma"))
                .add(FormField.textarea("history", "Medical History")
                        .value(historyText)
                        .placeholder("Previous surgeries, family history, notes..."))
                .submitText("Update Medical File")
                .onSubmit(values -> context.getPatientService().updateMedicalFile(
                        patient.getID(),
                        parseCsv(values.getString("allergies")),
                        parseCsv(values.getString("conditions")),
                        values.getString("history")))
                .show(window());
    }

    private void openDeactivateDialog(Patient patient) {
        FormBuilder.create("Deactivate Patient")
                .message("Deactivate \"" + patient.getName()
                        + "\"? Their medical history and past records will be preserved.")
                .submitText("Deactivate")
                .onSubmit(values -> context.getPatientService().deletePatient(patient.getID()))
                .show(window());
    }

    private void openActivateDialog(Patient patient) {
        FormBuilder.create("Activate Patient")
                .message("Activate \"" + patient.getName() + "\"? Their account will be restored to active status.")
                .submitText("Activate")
                .onSubmit(values -> context.getPatientService().activatePatient(patient.getID()))                                                                          
                .show(window());
    }

    // Data & filtering
    private void refreshPatients() {
        if (context.getAuthService().getCurrentUser() == null)
            return;

        allPatients = context.getPatientService().getPatients();
        applyFilters();

        if (selectedPatient != null) {
            Patient refreshed = context.getPatientService().findById(selectedPatient.getID());
            if (refreshed == null) {
                showDirectoryView();
            } else {
                selectedPatient = refreshed;
                updateDetailHeader();
                updateDetailBadges();
                detailTabs.refreshActive();
            }
        }
    }

    private void applyFilters() {
        String query = searchField.getText() == null ? "" : searchField.getText().trim().toLowerCase();
        String status = statusFilter.getSelectedValue();

        List<Patient> matches = allPatients.stream()
                .filter(p -> query.isEmpty()
                        || p.getName().toLowerCase().contains(query)
                        || p.getPhone().toLowerCase().contains(query)
                        || p.getID().toLowerCase().contains(query)
                        || shortId(p.getID()).toLowerCase().contains(query))
                .filter(p -> status == null || status.equals(ALL_STATUS)
                        || (status.equals("Active") && p.isActive())
                        || (status.equals("Inactive") && !p.isActive()))
                .toList();

        patientsTable.getItems().setAll(matches);
        countLabel.setText("Showing " + matches.size() + " of " + allPatients.size() + " patients");
    }

    // Formatting & helpers
    private String formatAge(Patient patient) {
        if (patient.getDob() == null)
            return "—";
        return Period.between(patient.getDob(), LocalDate.now()).getYears() + " yrs";
    }

    private String formatLastVisit(Patient patient) {
        Optional<LocalDate> latestConsultation = context.getConsultationService()
                .getConsultationsByPatient(patient.getID()).stream()
                .map(Consultation::getDateTime)
                .filter(dt -> dt != null)
                .map(dt -> dt.toLocalDate())
                .max(Comparator.naturalOrder());

        Optional<LocalDate> latestAppointment = hasPermission(Route.APPOINTMENTS, Action.READ)
                ? context.getAppointmentService()
                        .getAppointmentsByPatient(patient.getID()).stream()
                        .map(Appointment::getDateTime)
                        .filter(dt -> dt != null)
                        .map(dt -> dt.toLocalDate())
                        .max(Comparator.naturalOrder())
                : Optional.empty();

        LocalDate latest = latestConsultation.orElse(latestAppointment.orElse(null));
        if (latest == null)
            return "No visits";
        if (latest.equals(LocalDate.now()))
            return "Today";
        if (latest.equals(LocalDate.now().minusDays(1)))
            return "Yesterday";
        return latest.format(DATE_FORMAT);
    }

    private static String shortId(String uuid) {
        if (uuid == null)
            return "";
        return "P-" + uuid.substring(0, Math.min(6, uuid.length())).toUpperCase();
    }

    private static List<String> parseCsv(String raw) {
        if (raw == null || raw.isBlank())
            return List.of();
        return Arrays.stream(raw.split(","))
                .map(String::trim)
                .filter(s -> !s.isBlank())
                .toList();
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private Window window() {
        return patientsTable.getScene().getWindow();
    }
}
