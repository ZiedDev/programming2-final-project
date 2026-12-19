package com.medicare.Models.Scheduling;

import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class QueueEntry implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID = UUID.randomUUID().toString();
    private final String tokenNumber;
    private final String appointmentID; // ref -> Appointment ID
    private final String patientID; // ref -> Patient ID
    private final String doctorID; // ref -> Doctor ID
    private final LocalDateTime checkedInAt = LocalDateTime.now();
    private QueuePriority priority;
    private LocalDateTime calledAt; // null until the doctor calls the patient

    public QueueEntry(String tokenNumber, String appointmentID, String patientID, String doctorID,
            QueuePriority priority) {
        if (tokenNumber == null || tokenNumber.isBlank()) {
            throw new IllegalArgumentException("Token number cannot be blank");
        }
        if (appointmentID == null || appointmentID.isBlank()) {
            throw new IllegalArgumentException("Appointment ID cannot be blank");
        }
        if (patientID == null || patientID.isBlank()) {
            throw new IllegalArgumentException("Patient ID cannot be blank");
        }
        if (doctorID == null || doctorID.isBlank()) {
            throw new IllegalArgumentException("Doctor ID cannot be blank");
        }
        this.tokenNumber = tokenNumber;
        this.appointmentID = appointmentID;
        this.patientID = patientID;
        this.doctorID = doctorID;
        this.priority = priority == null ? QueuePriority.NORMAL : priority;
    }

    public String getID() {
        return ID;
    }

    public String getTokenNumber() {
        return tokenNumber;
    }

    public String getAppointmentID() {
        return appointmentID;
    }

    public String getPatientID() {
        return patientID;
    }

    public String getDoctorID() {
        return doctorID;
    }

    public LocalDateTime getCheckedInAt() {
        return checkedInAt;
    }

    public QueuePriority getPriority() {
        return priority;
    }

    public void setPriority(QueuePriority priority) {
        if (priority == null) {
            throw new IllegalArgumentException("Priority cannot be null");
        }
        this.priority = priority;
    }

    public LocalDateTime getCalledAt() {
        return calledAt;
    }

    public void setCalledAt(LocalDateTime calledAt) {
        this.calledAt = calledAt;
    }

    public boolean isCalled() {
        return calledAt != null;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof QueueEntry))
            return false;
        QueueEntry that = (QueueEntry) o;
        return Objects.equals(ID, that.ID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ID);
    }

    @Override
    public String toString() {
        return "QueueEntry{" +
                "tokenNumber='" + tokenNumber + '\'' +
                ", appointmentID='" + appointmentID + '\'' +
                ", priority=" + priority +
                ", checkedInAt=" + checkedInAt +
                ", calledAt=" + calledAt +
                '}';
    }
}
