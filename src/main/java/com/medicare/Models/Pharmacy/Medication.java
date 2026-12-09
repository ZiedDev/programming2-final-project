package com.medicare.Models.Pharmacy;

import java.io.Serializable;

public class Medication implements Serializable {
    private static final long serialVersionUID = 1L;

    // id
    // name
    // category
    // stockQuantity
    // reorderLevel
    // unitPrice
    // StockStatus [computed from stockQuantity & reorderLevel]
    // (referenced by Prescription & DispenseRecord)  (DERIVED)
}
