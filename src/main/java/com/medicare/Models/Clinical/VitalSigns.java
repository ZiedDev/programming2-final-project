package com.medicare.Models.Clinical;

import java.io.Serializable;

public class VitalSigns implements Serializable {
    private static final long serialVersionUID = 1L;

    private String bloodPressure;    // e.g. "120/80"
    private int heartRate;           // bpm
    private double temperature;      // Celsius
    private int oxygenSaturation;    // SpO2 % (0-100)

    public VitalSigns(String bloodPressure, int heartRate, double temperature, int oxygenSaturation) {
        setBloodPressure(bloodPressure);
        setHeartRate(heartRate);
        setTemperature(temperature);
        setOxygenSaturation(oxygenSaturation);
    }

    public String getBloodPressure() {
        return bloodPressure;
    }

    public void setBloodPressure(String bloodPressure) {
        if (bloodPressure == null || bloodPressure.isBlank()) {
            throw new IllegalArgumentException("Blood pressure cannot be blank");
        }
        this.bloodPressure = bloodPressure.trim();
    }

    public int getHeartRate() {
        return heartRate;
    }

    public void setHeartRate(int heartRate) {
        if (heartRate <= 0) {
            throw new IllegalArgumentException("Heart rate must be positive");
        }
        this.heartRate = heartRate;
    }

    public double getTemperature() {
        return temperature;
    }

    public void setTemperature(double temperature) {
        if (temperature <= 0) {
            throw new IllegalArgumentException("Temperature must be positive");
        }
        this.temperature = temperature;
    }

    public int getOxygenSaturation() {
        return oxygenSaturation;
    }

    public void setOxygenSaturation(int oxygenSaturation) {
        if (oxygenSaturation < 0 || oxygenSaturation > 100) {
            throw new IllegalArgumentException("Oxygen saturation must be between 0 and 100");
        }
        this.oxygenSaturation = oxygenSaturation;
    }

    @Override
    public String toString() {
        return String.format("BP: %s, HR: %d bpm, Temp: %.1f°C, SpO2: %d%%",
                bloodPressure, heartRate, temperature, oxygenSaturation);
    }
}
