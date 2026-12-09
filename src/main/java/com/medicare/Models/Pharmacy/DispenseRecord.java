package com.medicare.Models.Pharmacy;

import java.io.Serializable;

public class DispenseRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    // id
    // Prescription [ref -> ID]
    // Medication [ref -> ID]
    // pharmacist (User / PharmacistRole) [ref -> ID]
    // quantityDispensed
    // dispensedAt
}
