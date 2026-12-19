package com.medicare.ui.core;

import java.util.function.Consumer;

import com.medicare.Services.AuthService;
import com.medicare.Services.ConsultationService;
import com.medicare.Services.DoctorService;
import com.medicare.Services.PatientService;
import com.medicare.Services.PharmacyService;
public class AppContext {
    private final Consumer<Route> navigator;
    private final AuthService authService;
    private final DoctorService doctorService;
    private final PatientService patientService;
    private final PharmacyService pharmacyService;
    private final ConsultationService consultationService;

    public AppContext(Consumer<Route> navigator) {
        this.navigator = navigator;
        this.authService = new AuthService();
        this.doctorService = new DoctorService(authService);
        this.patientService = new PatientService(authService);
        this.pharmacyService = new PharmacyService(authService);
        this.consultationService = new ConsultationService(authService, patientService, doctorService, pharmacyService);
    }

    public AuthService getAuthService() {
        return authService;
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

    public ConsultationService getConsultationService() {
        return consultationService;
    }

    public void navigate(Route route) {
        navigator.accept(route);
    }
}
