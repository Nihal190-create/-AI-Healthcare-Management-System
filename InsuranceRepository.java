package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.Insurance;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface InsuranceRepository extends JpaRepository<Insurance, Long> {
    List<Insurance> findByPatientId(Long patientId);
}