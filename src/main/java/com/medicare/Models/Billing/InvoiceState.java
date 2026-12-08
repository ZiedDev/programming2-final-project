package com.medicare.Models.Billing;

public enum InvoiceState {
    UNPAID("Unpaid"),                 // No payment recorded
    PARTIALLY_PAID("Partially Paid"), // Some amount paid; balance remains
    PAID("Paid");                     // Invoice balance settled

    private final String value;

    InvoiceState(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
