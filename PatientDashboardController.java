package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.entity.Appointment;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import com.healthcare.healthcaremanagement.service.AppointmentService;
import com.healthcare.healthcaremanagement.service.NotificationService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class PatientDashboardController {

    private final UserRepository userRepository;
    private final AppointmentService appointmentService;
    private final NotificationService notificationService;

    public PatientDashboardController(UserRepository userRepository,
                                      AppointmentService appointmentService,
                                      NotificationService notificationService) {
        this.userRepository = userRepository;
        this.appointmentService = appointmentService;
        this.notificationService = notificationService;
    }

    @GetMapping("/patient/dashboard")
    public String dashboard(Authentication authentication, Model model) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        
        model.addAttribute("currentUser", user);
        
        // 1. Fetch Appointments (Yeh line missing thi!)
        List<Appointment> appointments = appointmentService.listForPatient(authentication.getName());
        model.addAttribute("appointments", appointments);
        
        // 2. Fetch Notifications (Reminders)
        model.addAttribute("notifications", notificationService.getNotificationsForUser(authentication.getName()));
        
        return "patient/dashboard";
    }
}