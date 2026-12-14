package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.dto.ConsultationRequest;
import com.healthcare.healthcaremanagement.dto.PrescriptionItem;
import com.healthcare.healthcaremanagement.entity.Appointment;
import com.healthcare.healthcaremanagement.service.MedicalRecordService;
import jakarta.validation.Valid;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

import java.util.List;

@Controller
public class DoctorConsultationController {

    private final MedicalRecordService medicalRecordService;

    public DoctorConsultationController(MedicalRecordService medicalRecordService) {
        this.medicalRecordService = medicalRecordService;
    }

    @GetMapping("/doctor/appointments/{id}/consult")
    public String consultForm(@PathVariable Long id,
                              Authentication authentication,
                              Model model,
                              RedirectAttributes ra) {
        try {
            Appointment appointment =
                    medicalRecordService.getAppointmentForConsultation(authentication.getName(), id);
            ConsultationRequest request = new ConsultationRequest();
            // Ensure at least one blank prescription row so the form binds
            request.setPrescriptions(List.of(new PrescriptionItem(), new PrescriptionItem(), new PrescriptionItem()));
            model.addAttribute("appointment", appointment);
            model.addAttribute("consultationRequest", request);
            return "doctor/consultation-form";
        } catch (IllegalArgumentException | AccessDeniedException e) {
            ra.addFlashAttribute("error", e.getMessage());
            return "redirect:/doctor/dashboard";
        }
    }

    @PostMapping("/doctor/appointments/{id}/consult")
    public String submitConsult(@PathVariable Long id,
                                @Valid @ModelAttribute("consultationRequest") ConsultationRequest request,
                                BindingResult bindingResult,
                                Authentication authentication,
                                Model model,
                                RedirectAttributes ra) {
        if (bindingResult.hasErrors()) {
            try {
                Appointment appointment =
                        medicalRecordService.getAppointmentForConsultation(authentication.getName(), id);
                model.addAttribute("appointment", appointment);
            } catch (Exception ignored) {
                ra.addFlashAttribute("error", "Appointment is no longer available for consultation.");
                return "redirect:/doctor/dashboard";
            }
            return "doctor/consultation-form";
        }

        try {
            medicalRecordService.completeConsultation(authentication.getName(), id, request);
            ra.addFlashAttribute("success",
                    "Consultation saved. Appointment marked COMPLETED.");
            return "redirect:/doctor/dashboard";
        } catch (IllegalArgumentException | AccessDeniedException e) {
            try {
                Appointment appointment =
                        medicalRecordService.getAppointmentForConsultation(authentication.getName(), id);
                model.addAttribute("appointment", appointment);
            } catch (Exception ignored) { /* ignore secondary failure */ }
            model.addAttribute("error", e.getMessage());
            return "doctor/consultation-form";
        }
    }
}