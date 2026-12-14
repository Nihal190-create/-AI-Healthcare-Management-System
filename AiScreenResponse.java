package com.healthcare.healthcaremanagement.dto;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;

/**
 * Mirrors the frozen FastAPI ScreenResponse schema.
 * Do not add or remove fields here without updating ai-service/app/schemas/response.py.
 *
 * @JsonIgnoreProperties(ignoreUnknown=true) so an additive change on the AI side
 * does not break the Java side during dev.
 */
@JsonIgnoreProperties(ignoreUnknown = true)
public class AiScreenResponse {

    private String prediction;
    private Double confidence;
    private String status;
    private String modelVersion;
    private String screeningType;
    private String errorMessage;
    private String disclaimer;

    public String getPrediction() { return prediction; }
    public void setPrediction(String prediction) { this.prediction = prediction; }

    public Double getConfidence() { return confidence; }
    public void setConfidence(Double confidence) { this.confidence = confidence; }

    public String getStatus() { return status; }
    public void setStatus(String status) { this.status = status; }

    public String getModelVersion() { return modelVersion; }
    public void setModelVersion(String modelVersion) { this.modelVersion = modelVersion; }

    public String getScreeningType() { return screeningType; }
    public void setScreeningType(String screeningType) { this.screeningType = screeningType; }

    public String getErrorMessage() { return errorMessage; }
    public void setErrorMessage(String errorMessage) { this.errorMessage = errorMessage; }

    public String getDisclaimer() { return disclaimer; }
    public void setDisclaimer(String disclaimer) { this.disclaimer = disclaimer; }
}