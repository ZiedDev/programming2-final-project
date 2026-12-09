package com.medicare.Models.Clinical;

public enum VisitType {
    FOLLOW_UP("Follow-up"),
    CONSULTATION("Consultation"),
    CHECK_UP("Check-up");

    private final String value;

    VisitType(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
