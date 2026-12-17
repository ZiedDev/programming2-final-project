package com.medicare.ui.core;

import java.util.function.Consumer;

import com.medicare.Services.AuthService;
import com.medicare.Exceptions.DataPersistenceException;
import com.medicare.Services.DoctorService;
import com.medicare.Services.PatientService;
public class AppContext {
    private final Consumer<Route> navigator;
    private final AuthService authService;
    private final DoctorService doctorService;
    private final PatientService patientService;

    public AppContext(Consumer<Route> navigator) {
        this.navigator = navigator;
        try {
            this.authService = new AuthService();
            this.doctorService = new DoctorService(authService);
            this.patientService = new PatientService(authService);
        } catch (DataPersistenceException e) {
            throw new RuntimeException("Failed to initialize services", e);
        }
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

    public void navigate(Route route) {
        navigator.accept(route);
    }
}
