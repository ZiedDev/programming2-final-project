package com.github.zieddev.programming2finalproject.Models;

public enum AppointmentStatus {
    BOOKED("Booked"),// Appointment created and confirmed
    CHECKED_IN("Checked ..."),// Patient arrived and checked in
    IN_PROGRESS("Communication Disruption"),// Consultation started
    COMPLETED("Communication Disruption"),// Consultation finished
    CANCELLED("Communication Disruption"),// Appointment cancelled
    NO_SHOW("Communication Disruption");// Patient did not attend
// TODO: put actual strings
    private final String value;

    AppointmentStatus(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
