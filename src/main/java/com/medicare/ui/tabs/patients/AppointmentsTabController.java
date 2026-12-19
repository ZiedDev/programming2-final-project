package com.medicare.ui.tabs.patients;

import com.medicare.Models.Clinical.Patient;
import com.medicare.Models.Scheduling.Appointment;
import com.medicare.Models.Scheduling.AppointmentStatus;
import com.medicare.Models.Scheduling.Doctor;
import com.medicare.ui.components.TableBuilder;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.theme.Accent;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;

import java.time.format.DateTimeFormatter;
import java.util.List;
import java.util.function.Supplier;

public class AppointmentsTabController extends PageController implements PatientAwareTab {
    private static final DateTimeFormatter DATE_TIME_FORMAT = DateTimeFormatter.ofPattern("MMM dd, yyyy HH:mm");

    @FXML private TableView<Appointment> appointmentsTable;

    private Supplier<Patient> patientSupplier;

    @Override
    public void setPatientSupplier(Supplier<Patient> patientSupplier) {
        this.patientSupplier = patientSupplier;
    }

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);

        Label emptyLabel = new Label("No appointments found for this patient.");
        emptyLabel.getStyleClass().add("muted-text");
        appointmentsTable.setPlaceholder(emptyLabel);

        TableBuilder.create(appointmentsTable)
                .column("Date & Time", a -> a.getDateTime() == null ? "—" : a.getDateTime().format(DATE_TIME_FORMAT)).width(150)
                .column("Doctor", this::resolveDoctorName).width(140)
                .column("Department", Appointment::getDepartmentName).width(130)
                .column("Visit Type", a -> a.getVisitType().toString()).width(110)
                .badge("Status",
                        a -> a.getStatus().toString(),
                        a -> statusAccent(a.getStatus())).width(115)
                .scrollable();
    }

    @Override
    public void onShow() {
        Patient patient = patientSupplier == null ? null : patientSupplier.get();
        if (patient == null || context.getAuthService().getCurrentUser() == null) {
            return;
        }

        List<Appointment> appointments = context.getAppointmentService().getAppointmentsByPatient(patient.getID());
        appointmentsTable.getItems().setAll(appointments);
    }

    private String resolveDoctorName(Appointment appointment) {
        String doctorId = appointment.getDoctorID();
        if (doctorId == null || doctorId.isBlank()) {
            return "—";
        }
        Doctor doctor = context.getDoctorService().findById(doctorId);
        return doctor != null ? doctor.getName() : doctorId;
    }

    private static Accent statusAccent(AppointmentStatus status) {
        return switch (status) {
            case BOOKED -> Accent.BLUE;
            case CHECKED_IN -> Accent.TEAL;
            case IN_PROGRESS -> Accent.AMBER;
            case COMPLETED -> Accent.GREEN;
            case CANCELLED, NO_SHOW -> Accent.RED;
        };
    }
}
