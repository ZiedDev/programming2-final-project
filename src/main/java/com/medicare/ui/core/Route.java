package com.medicare.ui.core;

public enum Route {
    LOGIN("Sign In", "fxml/pages/login.fxml"),
    HOME("Home", "fxml/pages/home.fxml"),
    PATIENTS("Patients", "fxml/pages/patients.fxml"),
    DOCTORS("Doctors & Depts", "fxml/pages/doctors.fxml"),
    USERS("Users", "fxml/pages/users.fxml"),
    PHARMACY("Pharmacy", "fxml/pages/pharmacy.fxml");
    private final String title;
    private final String fxmlPath;

    Route(String title, String fxmlPath) {
        this.title = title;
        this.fxmlPath = fxmlPath;
    }

    public String getTitle() { return title; }
    public String getFxmlPath() { return fxmlPath; }
}