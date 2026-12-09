package com.medicare.Models.Clinical;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

public class Patient implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID;
    private String name;
    private String phone;
    private String address;
    private LocalDate dob;
    private String emergencyContact;
    private boolean active;

    // appointments
    // invoices
    // medical file
}
