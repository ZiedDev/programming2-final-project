package com.medicare.Models.Clinical;

import java.io.Serializable;
import java.time.LocalDate;
import java.util.UUID;

public class Patient implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String id;
    private String name;
    private String phone;
    private String address;
    private LocalDate dob;
    private String emergencyContact;
    private boolean active;

    // medical history
    // appointments
    // invoices
    // medical file

    public Patient(String name, String phone, String address, LocalDate dob, String emergencyContact) {
        this.id = UUID.randomUUID().toString();
        this.name = name;
        this.phone = phone;
        this.address = address;
        this.dob = dob;
        this.emergencyContact = emergencyContact;
        this.active = true;
    }

    public String getId() {
        return id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address;
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        this.dob = dob;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = emergencyContact;
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }
}
