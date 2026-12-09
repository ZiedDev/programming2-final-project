package com.medicare.Models.Clinical;

import java.io.Serializable;

public class Consultation implements Serializable {
    private static final long serialVersionUID = 1L;

    // id
    // Appointment [ref -> ID, 0..1]
    // VisitType
    // Patient [ref -> ID]
    // Doctor [ref -> ID]
    // dateTime
    // symptoms
    // completed

    // VitalSigns [composes 1-1]
    // diagnosis
    // notes
    // List<Prescription> [aggregates -> IDs]
    // Invoice [ref -> ID, 0..1]
    // Medical Tests: List<String>
}
