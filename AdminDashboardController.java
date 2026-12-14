package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.AppointmentRepository;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class AdminDashboardController {

    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;

    public AdminDashboardController(UserRepository userRepository,
                                    AppointmentRepository appointmentRepository) {
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @GetMapping("/admin/dashboard")
    public String adminDashboard(Authentication authentication, Model model) {
        User currentUser = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated admin not found"));
        model.addAttribute("currentUser", currentUser);

        // Fetch counts from database
        long totalUsers = userRepository.count();
        long totalDoctors = userRepository.countByRole(com.healthcare.healthcaremanagement.entity.enums.Role.DOCTOR);
        long totalReceptionists = userRepository.countByRole(com.healthcare.healthcaremanagement.entity.enums.Role.RECEPTIONIST);
        long totalAppointments = appointmentRepository.count();

        // Add to model so HTML can display
        model.addAttribute("totalUsers", totalUsers);
        model.addAttribute("totalDoctors", totalDoctors);
        model.addAttribute("totalReceptionists", totalReceptionists);
        model.addAttribute("totalAppointments", totalAppointments);

        return "admin/dashboard";
    }
}