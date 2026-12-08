package com.github.zieddev.programming2finalproject.Models;

import java.io.Serializable;
import java.time.LocalDate;

public class Patient implements Serializable {
    private String ID; // TODO: this.ID = UUID.randomUUID().toString();
    private String name;
    private String phone;
    private String address;
    private LocalDate DOB;
    private String emergencyContact;

    // medical history
    // appointments
    // invoices
    // medical file

    // TODO: constructor and boilerplate
}
