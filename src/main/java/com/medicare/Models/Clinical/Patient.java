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
    private final MedicalFile medicalFile;

    public Patient(String name, String phone, String address, LocalDate dob, String emergencyContact) {
        setName(name);
        setPhone(phone);
        setAddress(address);
        setDob(dob);
        setEmergencyContact(emergencyContact);
        this.active = true;
        this.medicalFile = new MedicalFile();
    }

    public String getID() {
        return ID;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("Patient name cannot be blank");
        }
        this.name = name.trim();
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = validatePhone(phone, "Phone number");
    }

    private static String validatePhone(String value, String label) {
        if (value == null || value.isBlank()) {
            throw new IllegalArgumentException(label + " cannot be blank");
        }
        String trimmed = value.trim();
        if (!trimmed.matches("^\\+?[0-9\\s\\-()]+$")) {
            throw new IllegalArgumentException(
                    label + " may only contain digits, spaces, hyphens, parentheses, and an optional leading +");
        }
        int digits = trimmed.replaceAll("\\D", "").length();
        if (digits < 10 || digits > 15) {
            throw new IllegalArgumentException(label + " must contain between 10 and 15 digits");
        }
        return trimmed;
    }

    public String getAddress() {
        return address;
    }

    public void setAddress(String address) {
        this.address = address == null ? "" : address.trim();
    }

    public LocalDate getDob() {
        return dob;
    }

    public void setDob(LocalDate dob) {
        if (dob == null) {
            throw new IllegalArgumentException("Date of birth cannot be null");
        }
        if (dob.isAfter(LocalDate.now())) {
            throw new IllegalArgumentException("Date of birth cannot be in the future");
        }
        this.dob = dob;
    }

    public String getEmergencyContact() {
        return emergencyContact;
    }

    public void setEmergencyContact(String emergencyContact) {
        this.emergencyContact = validatePhone(emergencyContact, "Emergency phone number");
    }

    public boolean isActive() {
        return active;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public MedicalFile getMedicalFile() {
        return medicalFile;
    }

    @Override
    public String toString() {
        return name + " (" + phone + ")";
    }
}
