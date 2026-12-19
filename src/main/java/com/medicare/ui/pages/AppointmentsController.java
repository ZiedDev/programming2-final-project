package com.medicare.ui.pages;

import com.medicare.ui.components.TabView;
import com.medicare.ui.core.AppContext;
import com.medicare.ui.core.PageController;
import com.medicare.ui.tabs.appointments.AppointmentDialogs;
import com.medicare.ui.theme.AppIcon;
import javafx.fxml.FXML;
import javafx.scene.control.Button;
import javafx.scene.paint.Color;

public class AppointmentsController extends PageController {
    private static final String TAB_ALL = "all";

    @FXML private Button bookAppointmentButton;
    @FXML private TabView tabs;

    private final Runnable refreshObserver = this::handleDataChanged;

    @Override
    public void onInit(AppContext context) {
        super.onInit(context);
        bookAppointmentButton.setGraphic(AppIcon.ADD.size(16).color(Color.WHITE));
        tabs.addTab("weekly", "Weekly Schedule", "fxml/tabs/appointments/weekly_schedule_tab.fxml")
                .addTab(TAB_ALL, "All Appointments", "fxml/tabs/appointments/all_appointments_tab.fxml")
                .init(context);
    }

    @Override
    public void onShow() {
        context.getAppointmentService().subscribe(refreshObserver);
        context.getDoctorService().subscribe(refreshObserver);
        context.getPatientService().subscribe(refreshObserver);
        handleDataChanged();
    }

    @Override
    public void onHide() {
        context.getAppointmentService().unsubscribe(refreshObserver);
        context.getDoctorService().unsubscribe(refreshObserver);
        context.getPatientService().unsubscribe(refreshObserver);
    }

    @FXML
    private void handleBookAppointment() {
        AppointmentDialogs.openBookDialog(context, tabs.getScene().getWindow());
    }

    private void handleDataChanged() {
        boolean canBook = AppointmentDialogs.canBook(context);
        bookAppointmentButton.setVisible(canBook);
        bookAppointmentButton.setManaged(canBook);
        if (context.getAuthService().getCurrentUser() != null) {
            tabs.setBadge(TAB_ALL, context.getAppointmentService().getAppointments().size());
        }
        tabs.refreshActive();
    }
}
