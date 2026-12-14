package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import com.healthcare.healthcaremanagement.service.AppointmentService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class DoctorDashboardController {

    private final UserRepository userRepository;
    private final AppointmentService appointmentService;

    public DoctorDashboardController(UserRepository userRepository,
                                     AppointmentService appointmentService) {
        this.userRepository = userRepository;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/doctor/dashboard")
    public String doctorDashboard(Authentication authentication, Model model) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        model.addAttribute("currentUser", user);
        model.addAttribute("appointments",
                appointmentService.listForDoctor(authentication.getName()));
        return "doctor/dashboard";
    }
}