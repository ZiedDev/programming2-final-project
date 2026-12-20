package com.medicare.ui.core;

import com.medicare.ui.theme.AppIcon;

public enum Route {
    LOGIN("Sign In", "fxml/pages/login.fxml"),
    HOME("Home", "fxml/pages/home.fxml", AppIcon.HOME, ""),
    PATIENTS("Patients", "fxml/pages/patients.fxml", AppIcon.PATIENTS, "CLINICAL"),
    QUEUE("Patient Queue", "fxml/pages/queue.fxml", AppIcon.QUEUE, "CLINICAL"),
    APPOINTMENTS("Appointments", "fxml/pages/appointments.fxml", AppIcon.APPOINTMENTS, "CLINICAL"),
    CONSULTATIONS("Consultations", "fxml/pages/consultations.fxml", AppIcon.CONSULTATIONS, "CLINICAL"),
    DOCTORS("Doctors & Departments", "fxml/pages/doctors.fxml", AppIcon.DOCTORS, "OPERATIONS"),
    PHARMACY("Pharmacy", "fxml/pages/pharmacy.fxml", AppIcon.PHARMACY, "OPERATIONS"),
    BILLING("Billing", "fxml/pages/billing.fxml", AppIcon.BILLING, "OPERATIONS"),
    USERS("Users", "fxml/pages/users.fxml", AppIcon.USERS, "ADMIN");

    private final String title;
    private final String fxmlPath;
    private final AppIcon icon;
    private final String section;

    // For routes without a sidebar icon (e.g. LOGIN)
    Route(String title, String fxmlPath) {
        this(title, fxmlPath, null, "");
    }

    Route(String title, String fxmlPath, AppIcon icon, String section) {
        this.title = title;
        this.fxmlPath = fxmlPath;
        this.icon = icon;
        this.section = section;
    }

    public String getTitle() { return title; }
    public String getFxmlPath() { return fxmlPath; }
    public AppIcon getIcon() { return icon; }
    public String getSection() { return section; }
}
