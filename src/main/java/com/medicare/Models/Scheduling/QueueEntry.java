package com.medicare.Models.Scheduling;

import java.io.Serializable;

public class QueueEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    // tokenNumber
    // Appointment (optional) [ref -> ID, 0..1]
    // Patient [ref -> ID]
    // Doctor [ref -> ID]
    // QueuePriority
    // QueueStatus
    // checkedInAt
    // calledAt
}
