package com.healthcare.healthcaremanagement.dto;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

public class PatientTimelineItem {
    
    private LocalDateTime eventDate;
    private String title;
    private String description;
    private String eventType; // APPOINTMENT, PRESCRIPTION, AI_SCREENING, MEDICAL_RECORD
    private String status;    // PENDING, SUCCESS, FAILED etc.
    private String linkUrl;   // Optional: To view details

    public PatientTimelineItem(LocalDateTime eventDate, String title, String description, String eventType, String status, String linkUrl) {
        this.eventDate = eventDate;
        this.title = title;
        this.description = description;
        this.eventType = eventType;
        this.status = status;
        this.linkUrl = linkUrl;
    }

    public LocalDateTime getEventDate() { return eventDate; }
    public String getTitle() { return title; }
    public String getDescription() { return description; }
    public String getEventType() { return eventType; }
    public String getStatus() { return status; }
    public String getLinkUrl() { return linkUrl; }

    // Thymeleaf formatting ke liye helper method
    public String getFormattedDate() {
        return eventDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy, hh:mm a"));
    }
}