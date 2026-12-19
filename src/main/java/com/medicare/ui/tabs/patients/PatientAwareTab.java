package com.medicare.ui.tabs.patients;

import com.medicare.Models.Clinical.Patient;

import java.util.function.Supplier;

public interface PatientAwareTab {
    void setPatientSupplier(Supplier<Patient> patientSupplier);
}
