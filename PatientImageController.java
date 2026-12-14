package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.entity.AIScreeningResult;
import com.healthcare.healthcaremanagement.entity.MedicalImage;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import com.healthcare.healthcaremanagement.service.AiScreeningService;
import com.healthcare.healthcaremanagement.service.MedicalImageService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class PatientImageController {

    private final UserRepository userRepository;
    private final MedicalImageService medicalImageService;
    private final AiScreeningService aiScreeningService;

    public PatientImageController(UserRepository userRepository,
                                  MedicalImageService medicalImageService,
                                  AiScreeningService aiScreeningService) {
        this.userRepository = userRepository;
        this.medicalImageService = medicalImageService;
        this.aiScreeningService = aiScreeningService;
    }

    @GetMapping("/patient/images")
    public String list(Authentication authentication, Model model) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        model.addAttribute("currentUser", user);

        List<MedicalImage> images =
                medicalImageService.listForPatient(authentication.getName());
        model.addAttribute("images", images);

        // Latest AI result per image (only for images that have at least one result row)
        Map<Long, AIScreeningResult> latestResults = new HashMap<>();
        for (MedicalImage img : images) {
            AIScreeningResult latest = aiScreeningService.latestForImage(img.getId());
            if (latest != null) {
                latestResults.put(img.getId(), latest);
            }
        }
        model.addAttribute("latestResults", latestResults);

        return "patient/images/list";
    }

    @GetMapping("/patient/images/upload")
    public String uploadForm(Authentication authentication, Model model) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        model.addAttribute("currentUser", user);
        return "patient/images/upload";
    }

    @PostMapping("/patient/images/upload")
    public String upload(@RequestParam("file") MultipartFile file,
                         Authentication authentication,
                         Model model,
                         RedirectAttributes ra) {
        try {
            medicalImageService.upload(authentication.getName(), file);
            ra.addFlashAttribute("success",
                    "Image uploaded. You can now run AI screening.");
            return "redirect:/patient/images";
        } catch (IllegalArgumentException | IllegalStateException e) {
            User user = userRepository.findByEmail(authentication.getName())
                    .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
            model.addAttribute("currentUser", user);
            model.addAttribute("error", e.getMessage());
            return "patient/images/upload";
        }
    }

    // ================= PHASE 9B ADDITION =================

    @PostMapping("/patient/images/{id}/screen")
    public String screen(@PathVariable Long id,
                         Authentication authentication,
                         RedirectAttributes ra) {
        try {
            AiScreeningService.ScreenOutcome outcome =
                    aiScreeningService.screenImage(authentication.getName(), id);
            if (outcome.success()) {
                ra.addFlashAttribute("success", outcome.userMessage());
            } else {
                ra.addFlashAttribute("warning", outcome.userMessage());
            }
        } catch (IllegalArgumentException e) {
            // Authorization failure or image-not-found: not an AI failure
            ra.addFlashAttribute("error", e.getMessage());
        } catch (Exception e) {
            // Should never happen (service catches all), but defence in depth
            ra.addFlashAttribute("error",
                    "Screening could not be started. Please try again.");
        }
        return "redirect:/patient/images";
    }

    // ================= PHASE 9B ADDITION END =================
}