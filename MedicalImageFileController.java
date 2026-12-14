package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.entity.MedicalImage;
import com.healthcare.healthcaremanagement.service.MedicalImageService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;

import java.nio.file.Path;

@Controller
public class MedicalImageFileController {

    private static final Logger log = LoggerFactory.getLogger(MedicalImageFileController.class);

    private final MedicalImageService medicalImageService;

    public MedicalImageFileController(MedicalImageService medicalImageService) {
        this.medicalImageService = medicalImageService;
    }

    @GetMapping("/files/medical-images/{id}")
    public Object streamFile(@PathVariable Long id,
                             Authentication authentication,
                             Model model) {
        try {
            MedicalImageService.AuthorizedImage ai =
                    medicalImageService.getAuthorizedImage(authentication.getName(), id);

            MedicalImage img = ai.image();
            Path filePath = ai.path();

            MediaType mediaType = parseMediaType(img.getFileType());
            Resource resource = new FileSystemResource(filePath);

            return ResponseEntity.ok()
                    .contentType(mediaType)
                    .header(HttpHeaders.CONTENT_DISPOSITION,
                            "inline; filename=\"" + sanitizeFilename(img.getFileName()) + "\"")
                    .header(HttpHeaders.CACHE_CONTROL, "private, no-store")
                    .body(resource);

        } catch (AccessDeniedException e) {
            model.addAttribute("error", e.getMessage());
            return "error/access-denied";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "error/access-denied";
        } catch (Exception e) {
            log.error("Unexpected error streaming image {}: {}", id, e.getMessage(), e);
            model.addAttribute("error", "The image could not be loaded.");
            return "error/access-denied";
        }
    }

    private MediaType parseMediaType(String contentType) {
        if (contentType == null) return MediaType.APPLICATION_OCTET_STREAM;
        try {
            return MediaType.parseMediaType(contentType);
        } catch (Exception e) {
            return MediaType.APPLICATION_OCTET_STREAM;
        }
    }

    private String sanitizeFilename(String original) {
        if (original == null || original.isBlank()) return "image";
        // Prevent header injection: strip quotes, CR, LF, and backslashes
        return original.replaceAll("[\\r\\n\"\\\\]", "_");
    }
}