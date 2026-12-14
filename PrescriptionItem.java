package com.healthcare.healthcaremanagement.dto;

import jakarta.validation.constraints.NotBlank;

public class PrescriptionItem {

    @NotBlank(message = "Medicine name is required")
    private String medicineName;

    private String dosage;

    private String frequency;

    private String duration;

    private String instructions;

    public String getMedicineName() { return medicineName; }
    public void setMedicineName(String medicineName) { this.medicineName = medicineName; }

    public String getDosage() { return dosage; }
    public void setDosage(String dosage) { this.dosage = dosage; }

    public String getFrequency() { return frequency; }
    public void setFrequency(String frequency) { this.frequency = frequency; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public String getInstructions() { return instructions; }
    public void setInstructions(String instructions) { this.instructions = instructions; }
}