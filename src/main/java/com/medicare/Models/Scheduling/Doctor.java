package com.medicare.Models.Scheduling;

import java.io.Serializable;
import java.util.UUID;

public class Doctor implements Serializable {
    private static final long serialVersionUID = 1L;

    private boolean active;
    private String specialty;
    private String ID;
    private String name;
    private String userID; // Reference to User ID
    private String departmentID; // Reference to Department
    private WorkingSchedule workingSchedule; // Reference to Working Schedule
    // private List<Appointment> appointments; // List of Appointments , TODO :i
    // might need to reference by ID cuz their
    // lifecycle is independent, it might actually be better to keep doctorID in
    // appointment
    // private List<QueueEntry> queueEntries; // List of Queue Entries
    private int consultationFee; // Consultation fee in EGP

    public Doctor(String name, String specialty, String userID, String departmentID, WorkingSchedule workingSchedule,
            int consultationFee) {
        this.ID = UUID.randomUUID().toString();
        this.name = name;
        this.specialty = specialty;
        this.userID = userID;
        this.departmentID = departmentID;
        this.workingSchedule = workingSchedule; // TODO: maybe we want to make this using a builder
        this.consultationFee = consultationFee;
        this.active = true; // default to active
        // this.appointments = new ArrayList<>();
        // this.queueEntries = new ArrayList<>();
    }

    public Doctor(String name, String specialty, String departmentID,
            WorkingSchedule workingSchedule, int consultationFee) {
        this(name, specialty, null, departmentID, workingSchedule, consultationFee);
    }

    public String getName() {
        return name;
    }

    public String getSpecialty() {
        return specialty;
    }

    public boolean isActive() {
        return active;
    }

    public String getDepartmentID() {
        return departmentID;
    }

    public WorkingSchedule getWorkingSchedule() {
        return workingSchedule;
    }

    public int getConsultationFee() {
        return consultationFee;
    }

    public void setActive(boolean active) {
        this.active = active;
    }

    public void setSpecialty(String specialty) {
        this.specialty = specialty;
    }

    public void setDepartmentID(String departmentID) {
        this.departmentID = departmentID;
    }

    public void setWorkingSchedule(WorkingSchedule workingSchedule) {
        this.workingSchedule = workingSchedule;
    }

    public void setConsultationFee(int consultationFee) {
        this.consultationFee = consultationFee;
    }

    // public void addAppointment(Appointment appointment) {
    //     if (appointment != null && !appointments.contains(appointment)) {
    //         appointments.add(appointment);
    //     }
    // }

    // public void removeAppointment(Appointment appointment) {
    //     appointments.remove(appointment);
    // }

    // public void addQueueEntry(QueueEntry queueEntry) {
    //     if (queueEntry != null && !queueEntries.contains(queueEntry)) {
    //         queueEntries.add(queueEntry);
    //     }
    // }

    // public void removeQueueEntry(QueueEntry queueEntry) {
    //     queueEntries.remove(queueEntry);
    // }

    public String getID() {
        return ID;
    }

    public String getUserID() {
        return userID;
    }
    // ID
    // name
    // User [ref -> ID, 0..1]

    // Department [ref -> ID]
    // WorkingSchedule [composes 1-1]
    // List<Appointment> [aggregates -> IDs]
    // List<Consultation> [aggregates -> IDs] , consultation is just an appointment
    // ?
    // List<QueueEntry> [aggregates -> IDs]
    // consultation fees
}
