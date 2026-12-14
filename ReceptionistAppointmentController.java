package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.dto.RescheduleRequest;
import com.healthcare.healthcaremanagement.entity.Appointment;
import com.healthcare.healthcaremanagement.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class ReceptionistAppointmentController {

    private final AppointmentService appointmentService;

    public ReceptionistAppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping("/receptionist/appointments")
    public String listAppointments(Model model) {
        model.addAttribute("appointments", appointmentService.listAll());
        return "receptionist/appointments/list";
    }

    @PostMapping("/receptionist/appointments/{id}/confirm")
    public String confirm(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appointmentService.confirm(id);
            redirectAttributes.addFlashAttribute("success", "Appointment confirmed.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/receptionist/appointments";
    }

    @PostMapping("/receptionist/appointments/{id}/cancel")
    public String cancel(@PathVariable Long id, RedirectAttributes redirectAttributes) {
        try {
            appointmentService.cancel(id);
            redirectAttributes.addFlashAttribute("success", "Appointment cancelled.");
        } catch (IllegalArgumentException e) {
            redirectAttributes.addFlashAttribute("error", e.getMessage());
        }
        return "redirect:/receptionist/appointments";
    }

    @GetMapping("/receptionist/appointments/{id}/reschedule")
    public String reschedulePage(@PathVariable Long id, Model model) {
        Appointment appointment = appointmentService.getById(id);
        model.addAttribute("appointment", appointment);
        model.addAttribute("rescheduleRequest", new RescheduleRequest());
        return "receptionist/appointments/reschedule";
    }

    @PostMapping("/receptionist/appointments/{id}/reschedule")
    public String reschedule(@PathVariable Long id,
                             @Valid @ModelAttribute("rescheduleRequest") RescheduleRequest request,
                             BindingResult result,
                             Model model,
                             RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("appointment", appointmentService.getById(id));
            return "receptionist/appointments/reschedule";
        }
        try {
            appointmentService.reschedule(id, request);
            redirectAttributes.addFlashAttribute("success", "Appointment rescheduled.");
            return "redirect:/receptionist/appointments";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("appointment", appointmentService.getById(id));
            return "receptionist/appointments/reschedule";
        }
    }
}