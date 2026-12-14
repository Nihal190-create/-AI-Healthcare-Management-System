package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.AIScreeningResult;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AIScreeningResultRepository extends JpaRepository<AIScreeningResult, Long> {
    List<AIScreeningResult> findByMedicalImageId(Long medicalImageId);
}