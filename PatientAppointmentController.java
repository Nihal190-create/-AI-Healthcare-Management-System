package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.dto.BookAppointmentRequest;
import com.healthcare.healthcaremanagement.repository.DoctorRepository;
import com.healthcare.healthcaremanagement.service.AppointmentService;
import jakarta.validation.Valid;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
public class PatientAppointmentController {

    private final AppointmentService appointmentService;
    private final DoctorRepository doctorRepository;

    public PatientAppointmentController(AppointmentService appointmentService,
                                        DoctorRepository doctorRepository) {
        this.appointmentService = appointmentService;
        this.doctorRepository = doctorRepository;
    }

    // GET: Form dikhane ke liye (405 error isse fix hoga)
    @GetMapping("/patient/appointments/book")
    public String showBookForm(Model model) {
        if (!model.containsAttribute("bookRequest")) {
            model.addAttribute("bookRequest", new BookAppointmentRequest());
        }
        model.addAttribute("doctors", doctorRepository.findAll());
        return "patient/appointments/book";
    }

    // POST: Form submit karne ke liye
    @PostMapping("/patient/appointments/book")
    public String bookAppointment(@Valid @ModelAttribute("bookRequest") BookAppointmentRequest request,
                                  BindingResult result,
                                  Authentication authentication,
                                  Model model,
                                  RedirectAttributes redirectAttributes) {
        if (result.hasErrors()) {
            model.addAttribute("doctors", doctorRepository.findAll());
            return "patient/appointments/book";
        }
        try {
            appointmentService.bookAppointment(authentication.getName(), request);
            redirectAttributes.addFlashAttribute("success",
                    "Appointment booked. Status: PENDING. Receptionist will confirm it shortly.");
            return "redirect:/patient/dashboard";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            model.addAttribute("doctors", doctorRepository.findAll());
            return "patient/appointments/book";
        }
    }
}