package com.medicare.Models.Scheduling;

import java.io.Serializable;

// Sample departments: Cardiology, Pediatrics, Dermatology, Neurology, Orthopedics, General Medicine, Dentistry
public class Department implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String name;
    // List<Doctor> [aggregates -> IDs]
    // List<Appointment> [ref -> IDs]

    public Department(String name) {
        this.name = name;
    }

    public String getName() {
        return name;
    }

    @Override
    public String toString() {
        return name;
    }
}
