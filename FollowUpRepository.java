package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.FollowUp;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.util.List;

public interface FollowUpRepository extends JpaRepository<FollowUp, Long> {
    // Timeline aur patient history ke liye
    List<FollowUp> findByPatientIdOrderByRecommendedDateDesc(Long patientId);
    
    // Scheduler ke liye: Aaj ya kal ki due follow-ups
    List<FollowUp> findByStatusAndRecommendedDateLessThanEqual(
        com.healthcare.healthcaremanagement.entity.enums.FollowUpStatus status, 
        LocalDate date
    );
}