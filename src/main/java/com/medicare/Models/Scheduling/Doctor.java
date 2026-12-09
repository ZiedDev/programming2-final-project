package com.medicare.Models.Scheduling;

import java.io.Serializable;

public class Doctor implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean active;
    private String specialty;

    // ID
    // name
    // User [ref -> ID, 0..1]

    // Department [ref -> ID]
    // WorkingSchedule [composes 1-1]
    // List<Appointment> [aggregates -> IDs]
    // List<Consultation> [aggregates -> IDs]
    // List<QueueEntry> [aggregates -> IDs]
    // consultation fees
}
