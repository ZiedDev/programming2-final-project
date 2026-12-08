package com.medicare.Models.Pharmacy;

public enum PrescriptionStatus {
    PENDING("Pending"),                         // Awaiting pharmacy fulfillment
    PARTIALLY_FULFILLED("Partially Fulfilled"), // Some medication dispensed
    DISPENSED("Dispensed"),                     // Fully dispensed
    REJECTED("Rejected");                       // Rejected by pharmacy

    private final String value;

    PrescriptionStatus(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
