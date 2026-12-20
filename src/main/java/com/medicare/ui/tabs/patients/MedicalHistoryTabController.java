package com.medicare.ui.tabs.patients;

import com.medicare.Models.Clinical.Consultation;
import com.medicare.Models.Clinical.MedicalFile;
import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Roles.Action;
import com.medicare.Models.Scheduling.Doctor;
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

public class MedicalHistoryTabController extends PageController implements PatientAwareTab {
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");

    @FXML private Label allergiesLabel;
    @FXML private Label conditionsLabel;
    @FXML private Label historyLabel;
    @FXML private TableView<Consultation> consultationsTable;

    private Supplier<Patient> patientSupplier;

    @Override
    public void setPatientSupplier(Supplier<Patient> patientSupplier) {
        this.patientSupplier = patientSupplier;
    }

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        Label emptyLabel = new Label("No consultations recorded yet.");
        emptyLabel.getStyleClass().add("muted-text");
        consultationsTable.setPlaceholder(emptyLabel);

        TableBuilder.create(consultationsTable)
                .column("Date", c -> c.getDateTime() == null ? "—" : c.getDateTime().format(DATE_TIME_FORMAT)).width(150)
                .column("Doctor", this::resolveDoctorName).width(140)
                .column("Visit Type", c -> c.getVisitType() == null ? "—" : c.getVisitType().toString()).width(110)
                .column("Diagnosis", c -> (c.getDiagnosis() == null || c.getDiagnosis().isBlank()) ? "—" : c.getDiagnosis()).width(180)
                .badge("Status",
                        c -> c.isCompleted() ? "Completed" : "In Progress",
                        c -> c.isCompleted() ? Accent.GREEN : Accent.AMBER).width(110)
                .scrollable();
    }

    @Override
    public void onShow() {
        Patient patient = patientSupplier == null ? null : patientSupplier.get();
        if (patient == null || context.getAuthService().getCurrentUser() == null) {
            return;
        }

        MedicalFile file = context.getPatientService().getMedicalFile(patient.getID());
        allergiesLabel.setText(formatList(file == null ? null : file.getAllergies(), "None recorded"));
        conditionsLabel.setText(formatList(file == null ? null : file.getChronicConditions(), "None recorded"));
        historyLabel.setText(file == null || file.getMedicalHistory().isBlank()
                ? "No general medical history recorded."
                : file.getMedicalHistory());

        List<Consultation> consultations = context.getConsultationService().getConsultationsByPatient(patient.getID());
        consultationsTable.getItems().setAll(consultations);
    }

    private String resolveDoctorName(Consultation consultation) {
        String doctorId = consultation.getDoctorID();
        if (doctorId == null || doctorId.isBlank()) {
            return "—";
        }
        // Roles like Pharmacist cannot read the doctors directory
        if (!hasPermission(Route.DOCTORS, Action.READ)) {
            return "Doctor";
        }
        Doctor doctor = context.getDoctorService().findById(doctorId);
        return doctor != null ? doctor.getName() : "Doctor";
    }

    private boolean hasPermission(Route route, Action action) {
        User current = context.getAuthService().getCurrentUser();
        return current != null && current.getRole().hasPermission(route, action);
    }

    private static String formatList(List<String> items, String emptyText) {
        return (items == null || items.isEmpty()) ? emptyText : String.join(", ", items);
    }
}
