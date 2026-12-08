package com.github.zieddev.programming2finalproject.Models.Scheduling;

public enum AppointmentStatus {
    BOOKED("Booked"),           // Appointment created and confirmed
    CHECKED_IN("Checked In"),   // Patient arrived and checked in
    IN_PROGRESS("In Progress"), // Consultation started
    COMPLETED("Completed"),     // Consultation finished
    CANCELLED("Cancelled"),     // Appointment cancelled
    NO_SHOW("No Show");         // Patient did not attend

    private final String value;

    AppointmentStatus(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
