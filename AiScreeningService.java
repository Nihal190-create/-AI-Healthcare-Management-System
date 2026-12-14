package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.dto.AiScreenResponse;
import com.healthcare.healthcaremanagement.entity.AIScreeningResult;
import com.healthcare.healthcaremanagement.entity.MedicalImage;
import com.healthcare.healthcaremanagement.entity.enums.AiStatus;
import com.healthcare.healthcaremanagement.exception.AiServiceException;
import com.healthcare.healthcaremanagement.repository.AIScreeningResultRepository;
import com.healthcare.healthcaremanagement.repository.MedicalImageRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
public class AiScreeningService {

    private static final Logger log = LoggerFactory.getLogger(AiScreeningService.class);

    private final AiScreeningClient client;
    private final MedicalImageService medicalImageService;
    private final MedicalImageRepository medicalImageRepository;
    private final AIScreeningResultRepository screeningResultRepository;

    public AiScreeningService(AiScreeningClient client,
                              MedicalImageService medicalImageService,
                              MedicalImageRepository medicalImageRepository,
                              AIScreeningResultRepository screeningResultRepository) {
        this.client = client;
        this.medicalImageService = medicalImageService;
        this.medicalImageRepository = medicalImageRepository;
        this.screeningResultRepository = screeningResultRepository;
    }

    public record ScreenOutcome(boolean success, String userMessage, AiStatus resultingStatus) {}

    @Transactional
    public ScreenOutcome screenImage(String patientEmail, Long imageId) {
        // 1) Authorize + load bytes
        MedicalImage image = medicalImageService.getByIdForPatient(patientEmail, imageId);
        byte[] bytes = medicalImageService.readImageBytesForScreening(patientEmail, imageId);

        // 2) Mark in-progress
        medicalImageService.markAiStatus(imageId, AiStatus.PROCESSING);

        AiScreenResponse aiResponse;
        try {
            aiResponse = client.screen(bytes, image.getFileName(), image.getFileType());
        } catch (AiServiceException.Unavailable e) {
            log.warn("AI unavailable for image {}: {}", imageId, e.getMessage());
            persistFailure(image, "SERVICE_UNAVAILABLE", e.getMessage(), "stub-unknown");
            return new ScreenOutcome(false,
                    "AI service is currently unavailable. Your image has been saved. Please try again later.",
                    AiStatus.SERVICE_UNAVAILABLE);
        } catch (AiServiceException.Auth e) {
            log.error("AI auth failure for image {}: {}", imageId, e.getMessage());
            persistFailure(image, "FAILED", "AI service rejected our credentials.", "stub-unknown");
            return new ScreenOutcome(false,
                    "The AI service rejected the request. Please contact support.", AiStatus.FAILED);
        } catch (AiServiceException.BadRequest e) {
            log.info("AI rejected image {}: {}", imageId, e.getMessage());
            persistFailure(image, "UNSUPPORTED_FORMAT", e.getMessage(), "stub-unknown");
            return new ScreenOutcome(false,
                    "The AI service rejected this image as unsupported or invalid.", AiStatus.UNSUPPORTED_FORMAT);
        } catch (AiServiceException.Internal e) {
            log.error("AI internal error for image {}: {}", imageId, e.getMessage());
            persistFailure(image, "FAILED", "AI service encountered an internal error.", "stub-unknown");
            return new ScreenOutcome(false,
                    "The AI service encountered an internal error. Please try again later.", AiStatus.FAILED);
        } catch (AiServiceException.InvalidResponse e) {
            log.error("Invalid AI response for image {}: {}", imageId, e.getMessage());
            persistFailure(image, "FAILED", "AI service returned an invalid response.", "stub-unknown");
            return new ScreenOutcome(false,
                    "The AI service returned an unexpected response. Please try again later.", AiStatus.FAILED);
        } catch (Exception e) {
            // Fallback safety net - connection refused errors sometimes get wrapped here
            log.error("Unexpected error during screening of image {}: {}", imageId, e.getMessage(), e);
            
            // Check if underlying cause is connection/timeout related
            if (e.getCause() instanceof java.net.ConnectException || 
                e.getMessage().contains("Connection refused") || 
                e.getMessage().contains("timeout")) {
                persistFailure(image, "SERVICE_UNAVAILABLE", "AI service connection failed.", "stub-unknown");
                return new ScreenOutcome(false, "AI service is currently unavailable. Please try again later.", AiStatus.SERVICE_UNAVAILABLE);
            }

            persistFailure(image, "FAILED", "Unexpected error during screening.", "stub-unknown");
            return new ScreenOutcome(false,
                    "Screening could not be completed due to an unexpected error.", AiStatus.FAILED);
        }

        // 3) Happy path
        if (!"SUCCESS".equals(aiResponse.getStatus()) || aiResponse.getPrediction() == null || aiResponse.getConfidence() == null) {
            log.warn("AI returned non-success for image {}: status={}", imageId, aiResponse.getStatus());
            persistFailure(image, aiResponse.getStatus() == null ? "FAILED" : aiResponse.getStatus(),
                    aiResponse.getErrorMessage() != null ? aiResponse.getErrorMessage() : "AI service did not return a usable prediction.",
                    aiResponse.getModelVersion());
            AiStatus mapped = "UNSUPPORTED_FORMAT".equals(aiResponse.getStatus()) ? AiStatus.UNSUPPORTED_FORMAT : AiStatus.FAILED;
            return new ScreenOutcome(false, "AI screening did not produce a usable result.", mapped);
        }

        // 4) Persist success
        AIScreeningResult result = new AIScreeningResult();
        result.setMedicalImage(image);
        result.setScreeningType(aiResponse.getScreeningType());
        result.setPrediction(aiResponse.getPrediction());
        result.setConfidenceScore(aiResponse.getConfidence());
        result.setResultStatus("SUCCESS");
        result.setModelVersion(aiResponse.getModelVersion());
        result.setScreenedAt(LocalDateTime.now());
        screeningResultRepository.save(result);

        image.setAiStatus(AiStatus.SUCCESS);
        medicalImageRepository.save(image);

        log.info("Screening SUCCESS image={} prediction={}", imageId, aiResponse.getPrediction());
        String msg = String.format("Screening complete: %s (confidence %.0f%%).", aiResponse.getPrediction(), aiResponse.getConfidence() * 100);
        return new ScreenOutcome(true, msg, AiStatus.SUCCESS);
    }

    private void persistFailure(MedicalImage image, String resultStatus, String errorMessage, String modelVersion) {
        AIScreeningResult result = new AIScreeningResult();
        result.setMedicalImage(image);
        result.setScreeningType("chest_xray_pneumonia");
        result.setPrediction(null);
        result.setConfidenceScore(null);
        result.setResultStatus(resultStatus);
        result.setModelVersion(modelVersion != null ? modelVersion : "unknown");
        result.setScreenedAt(LocalDateTime.now());
        result.setErrorMessage(errorMessage);
        screeningResultRepository.save(result);

        AiStatus mapped = switch (resultStatus) {
            case "SUCCESS" -> AiStatus.SUCCESS;
            case "UNSUPPORTED_FORMAT" -> AiStatus.UNSUPPORTED_FORMAT;
            case "SERVICE_UNAVAILABLE" -> AiStatus.SERVICE_UNAVAILABLE;
            default -> AiStatus.FAILED;
        };
        image.setAiStatus(mapped);
        medicalImageRepository.save(image);
    }

    public List<AIScreeningResult> historyForImage(Long imageId) {
        return screeningResultRepository.findByMedicalImageId(imageId);
    }

    public AIScreeningResult latestForImage(Long imageId) {
        List<AIScreeningResult> all = screeningResultRepository.findByMedicalImageId(imageId);
        return all.isEmpty() ? null : all.get(all.size() - 1);
    }
}