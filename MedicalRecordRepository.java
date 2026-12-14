package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.MedicalRecord;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.util.Optional;

public interface MedicalRecordRepository extends JpaRepository<MedicalRecord, Long> {
    List<MedicalRecord> findByPatientIdOrderByVisitDateDesc(Long patientId);
    Optional<MedicalRecord> findByAppointmentId(Long appointmentId);
}