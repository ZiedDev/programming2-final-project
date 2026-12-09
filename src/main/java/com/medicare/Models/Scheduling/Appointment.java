package com.medicare.Models.Scheduling;

import java.io.Serializable;

public class Appointment implements Serializable {
    private static final long serialVersionUID = 1L;

    // id
    // Patient [ref -> ID]
    // Doctor [ref -> ID]
    // Department [ref -> ID]
    // dateTime
    // durationMinutes
    // VisitType
    // AppointmentStatus
    // QueueEntry [ref -> ID, 0..1 on CHECKED_IN]
    // Consultation [ref -> ID, 0..1 on COMPLETED]
    // notes
}
