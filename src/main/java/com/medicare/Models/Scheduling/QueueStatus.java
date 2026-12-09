package com.medicare.Models.Scheduling;

public enum QueueStatus {
    WAITING("Waiting"),                 // Checked in and waiting in queue
    CALLED("Called"),                   // Called by doctor
    IN_CONSULTATION("In Consultation"), // Currently with doctor
    SKIPPED("Skipped"),                 // Did not respond when called
    COMPLETED("Completed");             // Visit finished

    private final String value;

    QueueStatus(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
