package com.medicare.Models.Scheduling;

public enum QueuePriority {
    NORMAL("Normal"), // Standard queue priority
    HIGH("High"),     // Elevated priority case
    URGENT("Urgent"); // Immediate attention required

    private final String value;

    QueuePriority(String value) {
        this.value = value;
    }

    @Override
    public String toString() {
        return value;
    }
}
