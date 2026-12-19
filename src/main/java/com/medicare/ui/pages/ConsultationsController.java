package com.medicare.ui.pages;

import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Clinical.VitalSigns;
import com.medicare.Models.Pharmacy.Medication;
import com.medicare.Models.Pharmacy.Prescription;
import com.medicare.Models.Pharmacy.PrescriptionStatus;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.Models.Scheduling.QueueEntry;
import com.medicare.Models.Scheduling.QueuePriority;
import com.medicare.Models.Users.User;
import com.medicare.ui.components.NextPatientCard;
import com.medicare.ui.components.PatientContextPanel;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.components.form.FormBuilder;
import com.medicare.ui.components.form.FormField;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.Accent;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.scene.control.Button;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextArea;
import javafx.scene.control.TextField;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.stage.Window;

import java.time.Duration;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.Period;
import java.time.format.DateTimeFormatter;
import java.util.Comparator;
import java.util.List;

public class ConsultationsController extends PageController {
    private static final DateTimeFormatter DATE_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy");

    @FXML private NextPatientCard nextPatientCard;
    @FXML private PatientContextPanel patientContextPanel;

    @FXML private VBox emptyStatePane;
    @FXML private StackPane emptyIconCircle;
    @FXML private Label emptyTitleLabel;
    @FXML private Label emptyHintLabel;
    @FXML private VBox workspacePane;

    @FXML private Label patientNameLabel;
    @FXML private FlowPane headerAllergiesPane;
    @FXML private Label patientMetaLabel;

    @FXML private TextField bpField;
    @FXML private TextField heartRateField;
    @FXML private TextField tempField;
    @FXML private TextField spo2Field;
    @FXML private TextField symptomsField;
    @FXML private TextField diagnosisField;
    @FXML private TextArea notesArea;

    @FXML private Button addPrescriptionButton;
    @FXML private TableView<Prescription> prescriptionsTable;

    private Consultation activeConsultation;
    private String loadedConsultationId;
    private QueueEntry nextWaitingEntry;
    private final Runnable refreshObserver = this::refreshPage;

    // Lifecycle
    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        emptyIconCircle.getChildren().setAll(AppIcon.DOCTORS.size(28).color(Color.web("#0D9488")));
        addPrescriptionButton.setGraphic(AppIcon.ADD.size(14).color(Color.web("#0F766E")));
        nextPatientCard.setActions(this::handleSkipNext, this::handleCallNext);

        TableBuilder.create(prescriptionsTable)
                .column("Medication", this::medicationName).width(125)
                .column("Dosage", Prescription::getDosage).width(70)
                .column("Frequency", Prescription::getFrequency).width(90)
                .column("Duration", Prescription::getDuration).width(70)
                .column("Qty", p -> String.valueOf(p.getQuantityPrescribed())).width(45)
                .badge("Status",
                        p -> p.getStatus().toString(),
                        p -> prescriptionAccent(p.getStatus())).width(95)
                .scrollable();
    }

    @Override
    public void onShow() {
        // Subscribe so queue and consultation changes update this view live
        context.getQueueService().subscribe(refreshObserver);
        context.getConsultationService().subscribe(refreshObserver);
        refreshPage();
    }

    @Override
    public void onHide() {
        context.getQueueService().unsubscribe(refreshObserver);
        context.getConsultationService().unsubscribe(refreshObserver);
    }

    // Queue actions
    private void handleCallNext() {
        if (nextWaitingEntry == null) return;

        try {
            activeConsultation = context.getQueueService().callNext(nextWaitingEntry.getDoctorID());
            refreshPage();
        } catch (Exception e) {
            showError("Could not start consultation", e.getMessage());
        }
    }

    private void handleSkipNext() {
        if (nextWaitingEntry == null) return;

        QueueEntry entry = nextWaitingEntry;
        String name = patientName(entry.getPatientID(), entry.getTokenNumber());

        FormBuilder.create("Skip Patient")
                .message("Mark \"" + name + "\" (" + entry.getTokenNumber() + ") as No Show?")
                .submitText("Mark No Show")
                .onSubmit(values -> context.getQueueService().skip(entry.getID()))
                .show(window());
    }

    // Consultation actions
    @FXML
    private void handleComplete() {
        if (activeConsultation == null) return;

        if (diagnosisField.getText() == null || diagnosisField.getText().isBlank()) {
            showError("Cannot complete consultation", "Please enter a diagnosis before completing the consultation.");
            return;
        }

        FormBuilder.create("Complete Consultation")
                .message("Save all notes, complete this consultation, and generate the invoice?")
                .submitText("Complete")
                .onSubmit(values -> {
                    String consultationId = activeConsultation.getID();
                    saveConsultationFields();
                    context.getConsultationService().completeConsultation(consultationId);
                    context.getBillingService().generateInvoiceForCompletedConsultation(consultationId);
                    activeConsultation = null;
                    loadedConsultationId = null;
                    refreshPage();
                })
                .show(window());
    }

    @FXML
    private void handleAddPrescription() {
        if (activeConsultation == null) return;

        // Auto-save form fields before opening the modal so refreshing doesn't wipe input
        try {
            saveConsultationFields();
        } catch (Exception e) {
            showError("Could not save fields", e.getMessage());
            return;
        }

        List<Medication> medications = context.getPharmacyService().getActiveMedications();
        List<String> medicationNames = medications.stream().map(Medication::getName).toList();

        FormBuilder.create("Add Prescription")
                .add(FormField.choice("medication", "Medication", medicationNames)
                        .value(medicationNames.isEmpty() ? null : medicationNames.get(0))
                        .required())
                .row(
                        FormField.text("dosage", "Dosage").placeholder("e.g. 500mg").required(),
                        FormField.text("frequency", "Frequency").placeholder("e.g. Twice daily").required()
                )
                .row(
                        FormField.text("duration", "Duration").placeholder("e.g. 7 days").required(),
                        FormField.number("quantity", "Quantity").placeholder("e.g. 14").required()
                )
                .add(FormField.textarea("instructions", "Instructions").placeholder("Optional notes"))
                .submitText("Add Prescription")
                .onSubmit(values -> {
                    String selectedName = values.getString("medication");
                    Medication medication = medications.stream()
                            .filter(m -> m.getName().equals(selectedName))
                            .findFirst()
                            .orElseThrow(() -> new IllegalArgumentException("Medication not found: " + selectedName));

                    Prescription prescription = new Prescription(
                            activeConsultation.getID(),
                            medication.getMedicationID(),
                            values.getString("dosage"),
                            values.getString("frequency"),
                            values.getString("duration"),
                            values.getString("instructions"),
                            values.getInt("quantity")
                    );
                    context.getConsultationService().addPrescription(prescription);
                    refreshPrescriptions();
                })
                .show(window());
    }

    private void saveConsultationFields() {
        VitalSigns vitals = parseVitals();
        context.getConsultationService().updateConsultation(
                activeConsultation.getID(),
                vitals,
                symptomsField.getText(),
                diagnosisField.getText(),
                notesArea.getText(),
                activeConsultation.getMedicalTests()
        );
    }

    // Data & view sync
    private void refreshPage() {
        if (context.getAuthService().getCurrentUser() == null) return;

        Doctor doctor = currentDoctor();
        if (doctor == null) {
            showUnlinkedDoctorState();
            return;
        }

        activeConsultation = resolveActiveConsultation(doctor);
        refreshQueueCard(doctor);

        if (activeConsultation == null) {
            loadedConsultationId = null;
            showEmptyState();
        } else {
            showWorkspace(activeConsultation);
        }
    }

    private void showUnlinkedDoctorState() {
        activeConsultation = null;
        loadedConsultationId = null;
        nextWaitingEntry = null;
        nextPatientCard.showEmptyState();
        patientContextPanel.showEmptyState();

        setShown(emptyStatePane, true);
        setShown(workspacePane, false);
        emptyTitleLabel.setText("Doctor Account Required");
        emptyHintLabel.setText("Only linked doctor accounts can manage consultations.");
    }

    private void refreshQueueCard(Doctor doctor) {
        List<QueueEntry> waiting = context.getQueueService().getWaitingByDoctor(doctor.getID());

        if (waiting.isEmpty()) {
            nextWaitingEntry = null;
            nextPatientCard.showEmptyState();
            return;
        }

        nextWaitingEntry = waiting.get(0);
        Appointment appointment = context.getAppointmentService().findById(nextWaitingEntry.getAppointmentID());
        String visitType = appointment != null && appointment.getVisitType() != null
                ? appointment.getVisitType().toString()
                : "Visit";
        long waitMinutes = Math.max(0, Duration.between(nextWaitingEntry.getCheckedInAt(), LocalDateTime.now()).toMinutes());

        nextPatientCard.setWaitingCount(waiting.size());
        nextPatientCard.showPatient(
                nextWaitingEntry.getTokenNumber(),
                patientName(nextWaitingEntry.getPatientID(), "Unknown Patient"),
                visitType + " • " + waitMinutes + " min",
                nextWaitingEntry.getPriority().toString(),
                priorityAccent(nextWaitingEntry.getPriority())
        );
        nextPatientCard.setButtonsEnabled(context.getQueueService().canCall(nextWaitingEntry.getID()));
    }

    private void showEmptyState() {
        setShown(emptyStatePane, true);
        setShown(workspacePane, false);
        patientContextPanel.showEmptyState();
        emptyTitleLabel.setText("No Active Consultation");

        if (nextWaitingEntry == null) {
            emptyHintLabel.setText("No patients are waiting in the queue right now.");
            return;
        }

        String name = patientName(nextWaitingEntry.getPatientID(), "the next patient");
        emptyHintLabel.setText("Click Call on the next patient card to start examining "
                + name + " (" + nextWaitingEntry.getTokenNumber() + ").");
    }

    private void showWorkspace(Consultation consultation) {
        setShown(emptyStatePane, false);
        setShown(workspacePane, true);

        Patient patient = context.getPatientService().findById(consultation.getPatientID());
        QueueEntry queueEntry = context.getQueueService().findByAppointmentId(consultation.getAppointmentID());
        MedicalFile medicalFile = context.getConsultationService().getPatientMedicalFile(consultation.getPatientID());

        patientNameLabel.setText(patient != null ? patient.getName() : "Unknown Patient");
        fillHeaderAllergies(medicalFile);
        patientMetaLabel.setText(buildPatientMeta(patient, consultation, queueEntry));

        // Only overwrite inputs when opening a different consultation
        if (!consultation.getID().equals(loadedConsultationId)) {
            fillForm(consultation);
            loadedConsultationId = consultation.getID();
        }
        refreshContext(consultation, medicalFile);
        refreshPrescriptions();
    }

    private void fillForm(Consultation consultation) {
        VitalSigns vitals = consultation.getVitalSigns();
        bpField.setText(vitals != null ? vitals.getBloodPressure() : "");
        heartRateField.setText(vitals != null ? String.valueOf(vitals.getHeartRate()) : "");
        tempField.setText(vitals != null ? String.valueOf(vitals.getTemperature()) : "");
        spo2Field.setText(vitals != null ? String.valueOf(vitals.getOxygenSaturation()) : "");
        symptomsField.setText(safeText(consultation.getSymptoms()));
        diagnosisField.setText(safeText(consultation.getDiagnosis()));
        notesArea.setText(safeText(consultation.getNotes()));
    }

    private void refreshContext(Consultation consultation, MedicalFile medicalFile) {
        List<String> allergies = medicalFile != null ? medicalFile.getAllergies() : List.of();
        List<String> conditions = medicalFile != null ? medicalFile.getChronicConditions() : List.of();
        String history = medicalFile != null ? medicalFile.getMedicalHistory() : "";
        patientContextPanel.showPatient(allergies, conditions, history);

        List<Consultation> pastConsultations = context.getConsultationService()
                .getConsultationsByPatient(consultation.getPatientID()).stream()
                .filter(c -> c.isCompleted() && !c.getID().equals(consultation.getID()))
                .sorted(Comparator.comparing(Consultation::getDateTime, Comparator.nullsLast(Comparator.reverseOrder())))
                .toList();

        patientContextPanel.clearPastVisits();
        if (pastConsultations.isEmpty()) {
            patientContextPanel.showNoPastVisits();
            return;
        }
        for (Consultation past : pastConsultations) {
            String date = past.getDateTime() != null ? past.getDateTime().format(DATE_FORMAT) : "Unknown date";
            String diagnosis = safeText(past.getDiagnosis()).isBlank() ? "No diagnosis recorded" : past.getDiagnosis();
            List<Prescription> prescriptions = context.getConsultationService().getPrescriptions(past.getID());
            String summary = prescriptions.isEmpty()
                    ? "No prescriptions"
                    : String.join(", ", prescriptions.stream().map(this::medicationName).toList());
            patientContextPanel.addPastVisit(date + " • " + diagnosis, summary);
        }
    }

    private void refreshPrescriptions() {
        if (activeConsultation == null) {
            prescriptionsTable.getItems().clear();
            return;
        }
        prescriptionsTable.getItems().setAll(
                context.getConsultationService().getPrescriptions(activeConsultation.getID())
        );
    }

    // Lookup & formatting helpers
    private Doctor currentDoctor() {
        User currentUser = context.getAuthService().getCurrentUser();
        return currentUser == null ? null : context.getDoctorService().findByUserId(currentUser.getId());
    }

    private Consultation resolveActiveConsultation(Doctor doctor) {
        if (activeConsultation != null) {
            Consultation reloaded = context.getConsultationService().findById(activeConsultation.getID());
            if (reloaded != null && !reloaded.isCompleted()) return reloaded;
        }
        return context.getConsultationService().getActiveConsultationByDoctor(doctor.getID());
    }

    private VitalSigns parseVitals() {
        String bp = bpField.getText().trim();
        String hr = heartRateField.getText().trim();
        String temp = tempField.getText().trim();
        String spo2 = spo2Field.getText().trim();

        if (bp.isEmpty() && hr.isEmpty() && temp.isEmpty() && spo2.isEmpty()) return null;
        if (bp.isEmpty() || hr.isEmpty() || temp.isEmpty() || spo2.isEmpty()) {
            throw new IllegalArgumentException("Please fill in all 4 vital signs or leave them all blank.");
        }

        try {
            return new VitalSigns(bp, Integer.parseInt(hr), Double.parseDouble(temp), Integer.parseInt(spo2));
        } catch (NumberFormatException e) {
            throw new IllegalArgumentException("Heart Rate, Temp, and SpO2 must be valid numbers.");
        }
    }

    private String buildPatientMeta(Patient patient, Consultation consultation, QueueEntry queueEntry) {
        String shortId = patient == null ? "—" : "P-" + patient.getID().substring(0, Math.min(6, patient.getID().length())).toUpperCase();
        String age = patient == null || patient.getDob() == null
                ? "—"
                : Period.between(patient.getDob(), LocalDate.now()).getYears() + " yrs";
        String visitType = consultation.getVisitType() != null ? consultation.getVisitType().toString() : "Visit";
        String token = queueEntry != null ? queueEntry.getTokenNumber() : "—";
        return "ID: " + shortId + " • " + age + " • " + visitType + " • " + token;
    }

    private void fillHeaderAllergies(MedicalFile medicalFile) {
        headerAllergiesPane.getChildren().clear();
        boolean hasAllergies = medicalFile != null && !medicalFile.getAllergies().isEmpty();
        setShown(headerAllergiesPane, hasAllergies);
        if (!hasAllergies) return;

        for (String allergy : medicalFile.getAllergies()) {
            Label badge = new Label("⚠ " + allergy);
            badge.getStyleClass().addAll("status-badge", "badge-red");
            headerAllergiesPane.getChildren().add(badge);
        }
    }

    private String patientName(String patientId, String fallback) {
        Patient patient = context.getPatientService().findById(patientId);
        return patient != null ? patient.getName() : fallback;
    }

    private String medicationName(Prescription prescription) {
        Medication medication = context.getPharmacyService().findMedicationById(prescription.getMedicationId());
        return medication != null ? medication.getName() : prescription.getMedicationId();
    }

    private Accent priorityAccent(QueuePriority priority) {
        return switch (priority) {
            case URGENT -> Accent.RED;
            case HIGH -> Accent.AMBER;
            case NORMAL -> null;
        };
    }

    private Accent prescriptionAccent(PrescriptionStatus status) {
        return switch (status) {
            case PENDING -> Accent.AMBER;
            case PARTIALLY_FULFILLED -> Accent.BLUE;
            case DISPENSED -> Accent.GREEN;
            case REJECTED -> Accent.RED;
        };
    }

    private void showError(String title, String message) {
        FormBuilder.create(title)
                .message(message != null ? message : "Something went wrong.")
                .submitText("OK")
                .show(window());
    }

    private static void setShown(Node node, boolean shown) {
        node.setVisible(shown);
        node.setManaged(shown);
    }

    private static String safeText(String value) {
        return value == null ? "" : value;
    }

    private Window window() {
        return workspacePane.getScene().getWindow();
    }
}
