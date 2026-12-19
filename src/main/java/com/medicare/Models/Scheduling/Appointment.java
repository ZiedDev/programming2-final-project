package com.medicare.Models.Scheduling;

import com.medicare.Models.Clinical.VisitType;
import java.io.Serializable;
import java.time.LocalDateTime;
import java.util.Objects;
import java.util.UUID;

public class Appointment implements Serializable {
    private static final long serialVersionUID = 1L;

    private final String ID = UUID.randomUUID().toString();
    private String patientID; // ref -> Patient ID
    private String doctorID; // ref -> Doctor ID
    private String departmentName; // ref -> Department name
    private LocalDateTime dateTime;
    private int durationMinutes;
    private VisitType visitType;
    private AppointmentStatus status;
    private String queueEntryID; // 0..1, set on check-in
    private String consultationID; // 0..1, set when the consultation starts

    public Appointment(
            String patientID,
            String doctorID,
            String departmentName,
            LocalDateTime dateTime,
            int durationMinutes,
            VisitType visitType,
            AppointmentStatus status) {
        setPatientID(patientID);
        setDoctorID(doctorID);
        setDepartmentName(departmentName);
        setDateTime(dateTime);
        setDurationMinutes(durationMinutes);
        setVisitType(visitType);
        setStatus(status);
    }

    public String getID() {
        return ID;
    }

    public String getPatientID() {
        return patientID;
    }

    public void setPatientID(String patientID) {
        if (patientID == null || patientID.isBlank()) {
            throw new IllegalArgumentException("Patient ID cannot be blank");
        }
        this.patientID = patientID.trim();
    }

    public String getDoctorID() {
        return doctorID;
    }

    public void setDoctorID(String doctorID) {
        if (doctorID == null || doctorID.isBlank()) {
            throw new IllegalArgumentException("Doctor ID cannot be blank");
        }
        this.doctorID = doctorID.trim();
    }

    public String getDepartmentName() {
        return departmentName;
    }

    public void setDepartmentName(String departmentName) {
        if (departmentName == null || departmentName.isBlank()) {
            throw new IllegalArgumentException("Department name cannot be blank");
        }
        this.departmentName = departmentName.trim();
    }

    public LocalDateTime getDateTime() {
        return dateTime;
    }

    public void setDateTime(LocalDateTime dateTime) {
        if (dateTime == null) {
            throw new IllegalArgumentException("Appointment date and time cannot be null");
        }
        this.dateTime = dateTime;
    }

    public int getDurationMinutes() {
        return durationMinutes;
    }

    public void setDurationMinutes(int durationMinutes) {
        if (durationMinutes <= 0) {
            throw new IllegalArgumentException("Appointment duration must be positive");
        }
        this.durationMinutes = durationMinutes;
    }

    public LocalDateTime getEndTime() {
        return dateTime.plusMinutes(durationMinutes);
    }

    public VisitType getVisitType() {
        return visitType;
    }

    public void setVisitType(VisitType visitType) {
        if (visitType == null) {
            throw new IllegalArgumentException("Visit type cannot be null");
        }
        this.visitType = visitType;
    }

    public AppointmentStatus getStatus() {
        return status;
    }

    public void setStatus(AppointmentStatus status) {
        if (status == null) {
            throw new IllegalArgumentException("Appointment status cannot be null");
        }
        this.status = status;
    }

    public boolean isActive() {
        return status == AppointmentStatus.BOOKED
                || status == AppointmentStatus.CHECKED_IN
                || status == AppointmentStatus.IN_PROGRESS;
    }

    public String getQueueEntryID() {
        return queueEntryID;
    }

    public void setQueueEntryID(String queueEntryID) {
        this.queueEntryID = queueEntryID;
    }

    public String getConsultationID() {
        return consultationID;
    }

    public void setConsultationID(String consultationID) {
        this.consultationID = consultationID;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o)
            return true;
        if (!(o instanceof Appointment))
            return false;
        Appointment that = (Appointment) o;
        return Objects.equals(ID, that.ID);
    }

    @Override
    public int hashCode() {
        return Objects.hash(ID);
    }

    @Override
    public String toString() {
        return "Appointment{" +
                "ID='" + ID + '\'' +
                ", patientID='" + patientID + '\'' +
                ", doctorID='" + doctorID + '\'' +
                ", departmentName='" + departmentName + '\'' +
                ", dateTime=" + dateTime +
                ", durationMinutes=" + durationMinutes +
                ", visitType=" + visitType +
                ", status=" + status +
                '}';
    }
}
