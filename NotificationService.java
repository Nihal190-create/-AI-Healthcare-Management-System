package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.entity.*;
import com.healthcare.healthcaremanagement.entity.enums.NotificationStatus;
import com.healthcare.healthcaremanagement.entity.enums.NotificationType;
import com.healthcare.healthcaremanagement.repository.*;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class NotificationService {

    private final NotificationRepository notificationRepository;
    private final AppointmentRepository appointmentRepository;
    private final FollowUpRepository followUpRepository;

    public NotificationService(NotificationRepository notificationRepository,
                               AppointmentRepository appointmentRepository,
                               FollowUpRepository followUpRepository) {
        this.notificationRepository = notificationRepository;
        this.appointmentRepository = appointmentRepository;
        this.followUpRepository = followUpRepository;
    }

    @Scheduled(fixedRate = 30000)
    @Transactional
    public void generateReminders() {
        LocalDate today = LocalDate.now();
        LocalDate tomorrow = today.plusDays(1);
        LocalDateTime now = LocalDateTime.now();

        // Appointments
        List<Appointment> appointments = appointmentRepository.findAll();
        for (Appointment appt : appointments) {
            if (appt.getStatus().name().equals("CONFIRMED")) {
                if (appt.getAppointmentDate().equals(today) || appt.getAppointmentDate().equals(tomorrow)) {
                    if (!notificationRepository.existsByRelatedAppointmentIdAndNotificationType(appt.getId(), NotificationType.APPOINTMENT_REMINDER)) {
                        createNotification(appt.getPatient().getUser(), NotificationType.APPOINTMENT_REMINDER, 
                            "Upcoming Appointment Reminder", 
                            "You have an appointment with Dr. " + appt.getDoctor().getUser().getName() + " on " + appt.getAppointmentDate(), 
                            appt, null, now);
                    }
                }
            }
        }

        // Follow-ups
        List<FollowUp> followUps = followUpRepository.findAll();
        for (FollowUp fu : followUps) {
            if (fu.getStatus().name().equals("UPCOMING")) {
                if (fu.getRecommendedDate().equals(today) || fu.getRecommendedDate().equals(tomorrow)) {
                    if (!notificationRepository.existsByRelatedFollowUpIdAndNotificationType(fu.getId(), NotificationType.FOLLOW_UP_REMINDER)) {
                        createNotification(fu.getPatient().getUser(), NotificationType.FOLLOW_UP_REMINDER, 
                            "Follow-up Reminder", 
                            "Reminder for your follow-up with Dr. " + fu.getDoctor().getUser().getName() + ". Instructions: " + fu.getInstructions(), 
                            null, fu, now);
                    }
                }
            }
        }
    }

    private void createNotification(User user, NotificationType type, String title, String message, 
                                    Appointment appt, FollowUp fu, LocalDateTime time) {
        Notification n = new Notification();
        n.setUser(user);
        n.setNotificationType(type);
        n.setTitle(title);
        n.setMessage(message);
        n.setRelatedAppointment(appt);
        n.setRelatedFollowUp(fu);
        n.setScheduledAt(time);
        n.setStatus(NotificationStatus.SCHEDULED);
        notificationRepository.save(n);
        System.out.println(">>> Notification created for: " + user.getEmail());
    }

    // Yahan email se direct fetch kar rahe hain
    public List<Notification> getNotificationsForUser(String email) {
        return notificationRepository.findByUserEmailOrderByScheduledAtDesc(email);
    }
}