package com.medicare.Models.Scheduling;

import java.io.Serializable;

public class WorkingSchedule implements Serializable {
    private static final long serialVersionUID = 1L;

    // Doctor [ref -> ID, owned by Doctor]
    // workingDays / dayOfWeek
    // startTime
    // endTime
    // appointmentDurationMinutes
}
