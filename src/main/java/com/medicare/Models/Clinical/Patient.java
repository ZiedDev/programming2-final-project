package com.medicare.Models.Clinical;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

public class Patient implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID = UUID.randomUUID().toString();
    private String name;
    private String phone;
    private String address;
    private LocalDate dob;
    private String emergencyContact;
    private boolean active;

    // MedicalFile [composes 1-1]
    // List<Appointment> [aggregates -> IDs]
    // List<Consultation> [aggregates -> IDs]
    // List<Invoice> [aggregates -> IDs]
    // QueueEntry [ref -> active, 0..1]
}
