package com.github.zieddev.programming2finalproject.Models;

public enum InvoiceState {
    UNPAID("Booked"), // No payment recorded
    PARTIALLY_PAID("Checked ..."), // Some amount paid; balance remains
    PAID("Communication Disruption");// Invoice balance settled
    // TODO: put actual strings

    private final String value;

    InvoiceState(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
