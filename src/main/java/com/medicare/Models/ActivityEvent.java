package com.medicare.Models;

import java.io.Serializable;
import java.time.LocalDateTime;

public class ActivityEvent implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String message;
    private final LocalDateTime timestamp;

    public ActivityEvent(String message) {
        this.message = message;
        this.timestamp = LocalDateTime.now();
    }

    public String getMessage() {
        return message;
    }

    public LocalDateTime getTimestamp() {
        return timestamp;
    }
}
