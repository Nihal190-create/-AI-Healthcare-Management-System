package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.Notification;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface NotificationRepository extends JpaRepository<Notification, Long> {
    
    // Direct email se fetch karne ke liye (safer)
    @Query("SELECT n FROM Notification n WHERE n.user.email = :email ORDER BY n.scheduledAt DESC")
    List<Notification> findByUserEmailOrderByScheduledAtDesc(@Param("email") String email);
    
    boolean existsByRelatedAppointmentIdAndNotificationType(Long appointmentId, com.healthcare.healthcaremanagement.entity.enums.NotificationType type);
    boolean existsByRelatedFollowUpIdAndNotificationType(Long followUpId, com.healthcare.healthcaremanagement.entity.enums.NotificationType type);
}