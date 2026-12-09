package com.medicare.Models.Pharmacy;

import java.io.Serializable;

public class Prescription implements Serializable {
    private static final long serialVersionUID = 1L;
    // ID
    // Consultation

    // Medication [ref -> ID]
    // dosage
    // frequency
    // duration
    // instructions
    // quantityPrescribed
    // quantityDispensed
    // PrescriptionStatus
    // List<DispenseRecord> [aggregates -> IDs]
    // quantityPrescribed
    // quantityDispensed 
}
