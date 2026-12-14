package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.dto.PatientTimelineItem;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import com.healthcare.healthcaremanagement.service.TimelineService;
import org.springframework.security.core.Authentication;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class PatientTimelineController {

    private final UserRepository userRepository;
    private final TimelineService timelineService;

    public PatientTimelineController(UserRepository userRepository, TimelineService timelineService) {
        this.userRepository = userRepository;
        this.timelineService = timelineService;
    }

    @GetMapping("/patient/timeline")
    public String viewTimeline(Authentication authentication, Model model) {
        User user = userRepository.findByEmail(authentication.getName())
                .orElseThrow(() -> new IllegalStateException("Authenticated user not found"));
        model.addAttribute("currentUser", user);

        List<PatientTimelineItem> timelineItems = timelineService.getTimelineForPatient(authentication.getName());
        model.addAttribute("timelineItems", timelineItems);

        return "patient/timeline";
    }
}