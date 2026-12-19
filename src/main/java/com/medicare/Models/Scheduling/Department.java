package com.medicare.Models.Scheduling;

import java.io.Serializable;

// Sample departments: Cardiology, Pediatrics, Dermatology, Neurology, Orthopedics, General Medicine, Dentistry
public class Department implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    private boolean active;
    //private List<String> doctors; // TODO: maybe it's better if we keep a departmentID reference for each doctor  
    // List<Appointment> [ref -> IDs] , hmmm maybe make an appointment belong to a doctor not just to a department

    public Department(String name) {
        this.name = name;
        this.active = true;
    }

    public String getName() {
        return name;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    @Override
    public String toString() {
        return name;
    }
}
