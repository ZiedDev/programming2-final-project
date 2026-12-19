package com.medicare.Models.Clinical;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Objects;
import java.util.UUID;

public class Consultation implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID = UUID.randomUUID().toString();
    private String appointmentID;
    private VisitType visitType;
    private String patientID;
    private String doctorID;
    private LocalDateTime dateTime;
    private String symptoms;
    private boolean completed;

    private VitalSigns vitalSigns;
    private String diagnosis;
    private String notes;
    private List<String> prescriptionIDs = new ArrayList<>();
    private String invoiceID; // 0..1
    private List<String> medicalTests = new ArrayList<>();

    public String getID() {
        return ID;
    }

    public String getAppointmentID() {
        return appointmentID;
    }

    public void setAppointmentID(String appointmentID) {
        this.appointmentID = appointmentID;
    }

    public VisitType getVisitType() {
        return visitType;
    }

    public void setVisitType(VisitType visitType) {
        this.visitType = visitType;
    }

    public String getPatientID() {
        return patientID;
    }

    public void setPatientID(String patientID) {
        this.patientID = patientID;
    }

    public String getDoctorID() {
        return doctorID;
    }

    public void setDoctorID(String doctorID) {
        this.doctorID = doctorID;
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        this.dateTime = dateTime;
    }

    public String getSymptoms() {
        return symptoms;
    }

    public void setSymptoms(String symptoms) {
        this.symptoms = symptoms;
    }

    public boolean isCompleted() {
        return completed;
    }

    public void setCompleted(boolean completed) {
        this.completed = completed;
    }

    public VitalSigns getVitalSigns() {
        return vitalSigns;
    }

    public void setVitalSigns(VitalSigns vitalSigns) {
        this.vitalSigns = vitalSigns;
    }

    public String getDiagnosis() {
        return diagnosis;
    }

    public void setDiagnosis(String diagnosis) {
        this.diagnosis = diagnosis;
    }

    public String getNotes() {
        return notes;
    }

    public void setNotes(String notes) {
        this.notes = notes;
    }

    public List<String> getPrescriptionIDs() {
        return Collections.unmodifiableList(prescriptionIDs);
    }

    public void setPrescriptionIDs(List<String> prescriptionIDs) {
        this.prescriptionIDs = (prescriptionIDs == null) ? new ArrayList<>() : new ArrayList<>(prescriptionIDs);
    }

    public void addPrescriptionID(String prescriptionID) {
        if (prescriptionID != null) {
            this.prescriptionIDs.add(prescriptionID);
        }
    }

    public boolean removePrescriptionID(String prescriptionID) {
        return this.prescriptionIDs.remove(prescriptionID);
    }

    public String getInvoiceID() {
        return invoiceID;
    }

    public void setInvoiceID(String invoiceID) {
        this.invoiceID = invoiceID;
    }

    public List<String> getMedicalTests() {
        return Collections.unmodifiableList(medicalTests);
    }

    public void setMedicalTests(List<String> medicalTests) {
        this.medicalTests = (medicalTests == null) ? new ArrayList<>() : new ArrayList<>(medicalTests);
    }

    public void addMedicalTest(String medicalTest) {
        if (medicalTest != null) {
            this.medicalTests.add(medicalTest);
        }
    }

    public boolean removeMedicalTest(String medicalTest) {
        return this.medicalTests.remove(medicalTest);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Consultation))
            return false;
        Consultation that = (Consultation) o;
        return Objects.equals(ID, that.ID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ID);
    }

    @Override
    public String toString() {
        return "Consultation{" +
                "ID='" + ID + '\'' +
                ", appointmentID='" + appointmentID + '\'' +
                ", visitType=" + visitType +
                ", patientID='" + patientID + '\'' +
                ", doctorID='" + doctorID + '\'' +
                ", dateTime=" + dateTime +
                ", completed=" + completed +
                ", invoiceID='" + invoiceID + '\'' +
                ", prescriptionCount=" + prescriptionIDs.size() +
                ", medicalTestCount=" + medicalTests.size() +
                '}';
    }
}
