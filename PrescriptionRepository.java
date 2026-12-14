package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    List<Prescription> findByMedicalRecordId(Long medicalRecordId);
    List<Prescription> findByPatientIdOrderByCreatedAtDesc(Long patientId);
}