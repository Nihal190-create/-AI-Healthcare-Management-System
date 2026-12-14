package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.dto.FollowUpDto;
import com.healthcare.healthcaremanagement.entity.*;
import com.healthcare.healthcaremanagement.entity.enums.FollowUpStatus;
import com.healthcare.healthcaremanagement.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class FollowUpService {

    private final FollowUpRepository followUpRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;
    private final UserRepository userRepository;
    private final MedicalRecordRepository medicalRecordRepository;

    public FollowUpService(FollowUpRepository followUpRepository,
                           DoctorRepository doctorRepository,
                           PatientRepository patientRepository,
                           UserRepository userRepository,
                           MedicalRecordRepository medicalRecordRepository) {
        this.followUpRepository = followUpRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
        this.userRepository = userRepository;
        this.medicalRecordRepository = medicalRecordRepository;
    }

    @Transactional
    public FollowUp createFollowUp(String doctorEmail, Long patientId, Long medicalRecordId, FollowUpDto dto) {
        User user = userRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Doctor profile missing"));
        
        Patient patient = patientRepository.findById(patientId)
                .orElseThrow(() -> new IllegalArgumentException("Patient not found"));

        MedicalRecord record = null;
        if (medicalRecordId != null) {
            record = medicalRecordRepository.findById(medicalRecordId).orElse(null);
        }

        // FIX: Agar medical record nahi hai, toh ek dummy record banate hain taaki constraint fail na ho
        if (record == null) {
            record = new MedicalRecord();
            record.setPatient(patient);
            record.setDoctor(doctor);
            record.setVisitDate(LocalDate.now());
            record.setProblem("Follow-up recommended by doctor");
            record.setAssessment("Regular follow-up");
            record = medicalRecordRepository.save(record);
        }

        FollowUp followUp = new FollowUp();
        followUp.setDoctor(doctor);
        followUp.setPatient(patient);
        followUp.setMedicalRecord(record);
        followUp.setRecommendedDate(dto.getRecommendedDate());
        followUp.setInstructions(dto.getInstructions());
        followUp.setStatus(FollowUpStatus.UPCOMING);
        followUp.setUpdatedAt(LocalDateTime.now());

        return followUpRepository.save(followUp);
    }

    public List<FollowUp> getFollowUpsForPatient(Long patientId) {
        return followUpRepository.findByPatientIdOrderByRecommendedDateDesc(patientId);
    }

    @Transactional
    public void markCompleted(Long followUpId) {
        FollowUp followUp = followUpRepository.findById(followUpId)
                .orElseThrow(() -> new IllegalArgumentException("Follow-up not found"));
        followUp.setStatus(FollowUpStatus.COMPLETED);
        followUp.setUpdatedAt(LocalDateTime.now());
        followUpRepository.save(followUp);
    }
}