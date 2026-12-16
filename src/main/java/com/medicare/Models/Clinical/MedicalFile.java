package com.medicare.Models.Clinical;

import java.io.Serializable;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

public class MedicalFile implements Serializable {
    private static final long serialVersionUID = 1L;

    private final List<String> allergies;
    private final List<String> chronicConditions;
    private String medicalHistory;

    public MedicalFile() {
        this.allergies = new ArrayList<>();
        this.chronicConditions = new ArrayList<>();
        this.medicalHistory = "";
    }

    public MedicalFile(List<String> allergies, List<String> chronicConditions, String medicalHistory) {
        this();
        setAllergies(allergies);
        setChronicConditions(chronicConditions);
        setMedicalHistory(medicalHistory);
    }

    public List<String> getAllergies() {
        return Collections.unmodifiableList(allergies);
    }

    public void setAllergies(List<String> allergies) {
        this.allergies.clear();
        if (allergies != null) {
            for (String item : allergies) {
                addAllergy(item);
            }
        }
    }

    public void addAllergy(String allergy) {
        if (allergy != null && !allergy.isBlank()) {
            String trimmed = allergy.trim();
            if (allergies.stream().noneMatch(a -> a.equalsIgnoreCase(trimmed))) {
                allergies.add(trimmed);
            }
        }
    }

    public void removeAllergy(String allergy) {
        if (allergy != null) {
            allergies.removeIf(a -> a.equalsIgnoreCase(allergy.trim()));
        }
    }

    public List<String> getChronicConditions() {
        return Collections.unmodifiableList(chronicConditions);
    }

    public void setChronicConditions(List<String> chronicConditions) {
        this.chronicConditions.clear();
        if (chronicConditions != null) {
            for (String item : chronicConditions) {
                addChronicCondition(item);
            }
        }
    }

    public void addChronicCondition(String condition) {
        if (condition != null && !condition.isBlank()) {
            String trimmed = condition.trim();
            if (chronicConditions.stream().noneMatch(c -> c.equalsIgnoreCase(trimmed))) {
                chronicConditions.add(trimmed);
            }
        }
    }

    public void removeChronicCondition(String condition) {
        if (condition != null) {
            chronicConditions.removeIf(c -> c.equalsIgnoreCase(condition.trim()));
        }
    }

    public String getMedicalHistory() {
        return medicalHistory;
    }

    public void setMedicalHistory(String medicalHistory) {
        this.medicalHistory = medicalHistory == null ? "" : medicalHistory.trim();
    }
}
