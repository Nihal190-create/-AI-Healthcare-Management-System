package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.MedicalImage;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface MedicalImageRepository extends JpaRepository<MedicalImage, Long> {
    List<MedicalImage> findByPatientIdOrderByUploadedAtDesc(Long patientId);
    List<MedicalImage> findByMedicalRecordId(Long medicalRecordId);
}