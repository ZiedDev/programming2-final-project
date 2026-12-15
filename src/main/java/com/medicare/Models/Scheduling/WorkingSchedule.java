package com.medicare.Models.Scheduling;

import java.io.Serializable;
import java.time.DayOfWeek;
import java.time.Duration;
import java.time.LocalTime;
import java.util.Collections;
import java.util.HashSet;
import java.util.Objects;
import java.util.Set;

public class WorkingSchedule implements Serializable {
    private static final long serialVersionUID = 1L;

    private final Set<DayOfWeek> workingDays;
    private LocalTime startTime;
    private LocalTime endTime;
    private Duration appointmentDuration;

    public WorkingSchedule(
            Set<DayOfWeek> workingDays,
            LocalTime startTime,
            LocalTime endTime,
            Duration appointmentDuration) {
        Objects.requireNonNull(workingDays, "workingDays cannot be null");
        Objects.requireNonNull(startTime, "startTime cannot be null");
        Objects.requireNonNull(endTime, "endTime cannot be null");
        Objects.requireNonNull(appointmentDuration, "appointmentDuration cannot be null");
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        if (appointmentDuration.isZero() || appointmentDuration.isNegative()) {
            throw new IllegalArgumentException("appointmentDuration must be positive");
        }

        this.workingDays = new HashSet<>(workingDays);
        this.startTime = startTime;
        this.endTime = endTime;
        this.appointmentDuration = appointmentDuration;
    }

    public void setWorkingDays(Set<DayOfWeek> workingDays) {
        Objects.requireNonNull(workingDays, "workingDays cannot be null");
        this.workingDays.clear();
        this.workingDays.addAll(workingDays);
    }

    public void setHours(LocalTime startTime, LocalTime endTime) {
        Objects.requireNonNull(startTime, "startTime cannot be null");
        Objects.requireNonNull(endTime, "endTime cannot be null");
        if (!startTime.isBefore(endTime)) {
            throw new IllegalArgumentException("startTime must be before endTime");
        }
        this.startTime = startTime;
        this.endTime = endTime;
    }

    public void setAppointmentDuration(Duration appointmentDuration) {
        Objects.requireNonNull(appointmentDuration, "appointmentDuration cannot be null");
        if (appointmentDuration.isZero() || appointmentDuration.isNegative()) {
            throw new IllegalArgumentException("appointmentDuration must be positive");
        }
        this.appointmentDuration = appointmentDuration;
    }

    public Set<DayOfWeek> getWorkingDays() {
        return Collections.unmodifiableSet(workingDays); 
    }

    public LocalTime getStartTime() {
        return startTime;
    }

    public LocalTime getEndTime() {
        return endTime;
    }

    public Duration getAppointmentDuration() {
        return appointmentDuration;
    }

    // Doctor [ref -> ID, owned by Doctor] is this really needed ? isn't a schedule
    // a sub object of doctor and a doctor just owns it ?
    // workingDays / dayOfWeek
    // startTime
    // endTime
    // appointmentDurationMinutes
}
