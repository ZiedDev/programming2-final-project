package com.github.zieddev.programming2finalproject.Models;

import java.io.Serializable;

public class Department implements Serializable {
    // Cardiology("Booked"), // No payment recorded
    // Pediatrics("Checked ..."), // Some amount paid; balance remains
    // Dermatology("Communication Disruption"),// Invoice balance settled
    // Neurology("Communication Disruption"),// Invoice balance settled
    // Orthopedics("Communication Disruption"),// Invoice balance settled
    // GeneralMedicine("Communication Disruption"),// Invoice balance settled
    // Dentistry("Communication Disruption");// Invoice balance settled
    

    private final String value;

    Department(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
