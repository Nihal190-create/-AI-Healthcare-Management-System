package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.dto.FollowUpDto;
import com.healthcare.healthcaremanagement.entity.*;
import com.healthcare.healthcaremanagement.repository.FollowUpRepository;
import com.healthcare.healthcaremanagement.repository.PatientRepository;
import com.healthcare.healthcaremanagement.service.AiScreeningService;
import com.healthcare.healthcaremanagement.service.FollowUpService;
import com.healthcare.healthcaremanagement.service.MedicalImageService;
import com.healthcare.healthcaremanagement.service.MedicalRecordService;
import com.healthcare.healthcaremanagement.service.PrescriptionService;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Controller
public class DoctorPatientHistoryController {

    private final PatientRepository patientRepository;
    private final FollowUpRepository followUpRepository;
    private final MedicalRecordService medicalRecordService;
    private final PrescriptionService prescriptionService;
    private final MedicalImageService medicalImageService;
    private final AiScreeningService aiScreeningService;
    private final FollowUpService followUpService;

    public DoctorPatientHistoryController(PatientRepository patientRepository,
                                          FollowUpRepository followUpRepository,
                                          MedicalRecordService medicalRecordService,
                                          PrescriptionService prescriptionService,
                                          MedicalImageService medicalImageService,
                                          AiScreeningService aiScreeningService,
                                          FollowUpService followUpService) {
        this.patientRepository = patientRepository;
        this.followUpRepository = followUpRepository;
        this.medicalRecordService = medicalRecordService;
        this.prescriptionService = prescriptionService;
        this.medicalImageService = medicalImageService;
        this.aiScreeningService = aiScreeningService;
        this.followUpService = followUpService;
    }

    @Transactional(readOnly = true)
    @GetMapping("/doctor/patient/{patientId}/history")
    public String patientHistory(@PathVariable String patientId,
                                 Authentication authentication,
                                 Model model) {
        Long id;
        try {
            id = Long.parseLong(patientId);
        } catch (NumberFormatException e) {
            model.addAttribute("error", "Invalid patient id in URL.");
            return "error/access-denied";
        }

        Patient patient = patientRepository.findById(id).orElse(null);
        if (patient == null) {
            model.addAttribute("error", "Patient not found.");
            return "error/access-denied";
        }

        try {
            List<MedicalRecord> records = medicalRecordService.getHistoryForDoctor(authentication.getName(), id);

            Map<Long, List<Prescription>> prescriptionsByRecord = new HashMap<>();
            for (MedicalRecord r : records) {
                prescriptionsByRecord.put(r.getId(), prescriptionService.listForMedicalRecord(r.getId()));
            }

            User patientUser = patient.getUser();
            List<MedicalImage> images = medicalImageService.listForDoctorViewingPatient(authentication.getName(), id);
            List<FollowUp> followUps = followUpService.getFollowUpsForPatient(id);

            model.addAttribute("patient", patient);
            model.addAttribute("patientUser", patientUser);
            model.addAttribute("records", records);
            model.addAttribute("prescriptionsByRecord", prescriptionsByRecord);
            model.addAttribute("followUps", followUps);
            model.addAttribute("images", images);

            // Timeline results
            Map<Long, AIScreeningResult> latestResults = new HashMap<>();
            for (MedicalImage img : images) {
                AIScreeningResult latest = aiScreeningService.latestForImage(img.getId());
                if (latest != null) {
                    latestResults.put(img.getId(), latest);
                }
            }
            model.addAttribute("latestResults", latestResults);

            // Empty DTO for the follow-up form
            if (!model.containsAttribute("followUpDto")) {
                model.addAttribute("followUpDto", new FollowUpDto());
            }

            return "doctor/patient-history";
        } catch (AccessDeniedException e) {
            model.addAttribute("error", e.getMessage());
            return "error/access-denied";
        }
    }

    @PostMapping("/doctor/patient/{patientId}/follow-up")
    public String addFollowUp(@PathVariable Long patientId,
                              @Valid @ModelAttribute("followUpDto") FollowUpDto dto,
                              BindingResult result,
                              Authentication authentication,
                              RedirectAttributes ra) {
        if (result.hasErrors()) {
            ra.addFlashAttribute("org.springframework.validation.BindingResult.followUpDto", result);
            ra.addFlashAttribute("followUpDto", dto);
            ra.addFlashAttribute("error", "Please check the follow-up details.");
            return "redirect:/doctor/patient/" + patientId + "/history";
        }

        try {
            // Note: medicalRecordId is null for now, we will add it later if needed
            followUpService.createFollowUp(authentication.getName(), patientId, null, dto);
            ra.addFlashAttribute("success", "Follow-up recommended successfully.");
        } catch (Exception e) {
            ra.addFlashAttribute("error", "Could not save follow-up: " + e.getMessage());
        }

        return "redirect:/doctor/patient/" + patientId + "/history";
    }
}