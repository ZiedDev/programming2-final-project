package com.medicare.ui.core;

import com.medicare.ui.theme.AppIcon;

public enum Route {
    LOGIN("Sign In", "fxml/pages/login.fxml"),
    HOME("Home", "fxml/pages/home.fxml", AppIcon.HOME),
    PATIENTS("Patients", "fxml/pages/patients.fxml", AppIcon.PATIENTS),
    QUEUE("Patient Queue", "fxml/pages/queue.fxml", AppIcon.QUEUE),
    CONSULTATIONS("Consultations", "fxml/pages/consultations.fxml", AppIcon.CONSULTATIONS),
    APPOINTMENTS("Appointments", "fxml/pages/appointments.fxml", AppIcon.APPOINTMENTS),
    DOCTORS("Doctors & Depts", "fxml/pages/doctors.fxml", AppIcon.DOCTORS),
    USERS("Users", "fxml/pages/users.fxml", AppIcon.USERS),
    PHARMACY("Pharmacy", "fxml/pages/pharmacy.fxml", AppIcon.PHARMACY),
    BILLING("Billing", "fxml/pages/billing.fxml", AppIcon.BILLING);

    private final String title;
    private final String fxmlPath;
    private final AppIcon icon;

    // For routes without a sidebar icon (e.g. LOGIN)
    Route(String title, String fxmlPath) {
        this(title, fxmlPath, null);
    }

    Route(String title, String fxmlPath, AppIcon icon) {
        this.title = title;
        this.fxmlPath = fxmlPath;
        this.icon = icon;
    }

    public String getTitle() { return title; }
    public String getFxmlPath() { return fxmlPath; }
    public AppIcon getIcon() { return icon; }
}
