package com.medicare.ui.core;

import java.util.function.Consumer;

import com.medicare.Services.AppointmentService;
import com.medicare.Services.AuthService;
import com.medicare.Services.ConsultationService;
import com.medicare.Services.BillingService;
import com.medicare.Services.DoctorService;
import com.medicare.Services.PatientService;
import com.medicare.Services.PharmacyService;
import com.medicare.Services.ProtectedUserService;
import com.medicare.Services.QueueService;
import com.medicare.Services.ReportService;
import com.medicare.Services.UserManagement;
import com.medicare.Services.UserService;

public class AppContext {
    private final Consumer<Route> navigator;
    private final AuthService authService;
    private final UserManagement userService;
    private final DoctorService doctorService;
    private final PatientService patientService;
    private final PharmacyService pharmacyService;
    private final BillingService billingService;
    private final AppointmentService appointmentService;
    private final QueueService queueService;
    private final ConsultationService consultationService;
    private final ReportService reportService;

    public AppContext(Consumer<Route> navigator) {
        this.navigator = navigator;
        UserService rawUserService = new UserService();
        this.authService = new AuthService(rawUserService);
        this.userService = new ProtectedUserService(rawUserService, authService);
        this.doctorService = new DoctorService(authService);
        this.patientService = new PatientService(authService);
        this.pharmacyService = new PharmacyService(authService);
        this.appointmentService = new AppointmentService(authService, patientService, doctorService);
        this.consultationService = new ConsultationService(authService, patientService, doctorService, pharmacyService, appointmentService);
        this.queueService = new QueueService(authService, appointmentService, consultationService);
        this.billingService = new BillingService(authService, consultationService, pharmacyService, doctorService);
        this.reportService = new ReportService(authService, patientService, doctorService,
                appointmentService, queueService, consultationService, billingService);
    }

    public AuthService getAuthService() {
        return authService;
    }

    public UserManagement getUserService() {
        return userService;
    }

    public DoctorService getDoctorService() {
        return doctorService;
    }

    public PatientService getPatientService() {
        return patientService;
    }

    public PharmacyService getPharmacyService() {
        return pharmacyService;
    }

    public AppointmentService getAppointmentService() {
        return appointmentService;
    }

    public QueueService getQueueService() {
        return queueService;
    }

    public ConsultationService getConsultationService() {
        return consultationService;
    }

    public BillingService getBillingService() {
        return billingService;
    }

    public ReportService getReportService() {
        return reportService;
    }

    public void navigate(Route route) {
        navigator.accept(route);
    }
}
