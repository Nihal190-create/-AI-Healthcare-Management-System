package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.dto.ConsultationRequest;
import com.healthcare.healthcaremanagement.dto.PrescriptionItem;
import com.healthcare.healthcaremanagement.entity.*;
import com.healthcare.healthcaremanagement.entity.enums.AppointmentStatus;
import com.healthcare.healthcaremanagement.repository.*;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;

@Service
public class MedicalRecordService {

    private final MedicalRecordRepository medicalRecordRepository;
    private final AppointmentRepository appointmentRepository;
    private final PrescriptionRepository prescriptionRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final FollowUpRepository followUpRepository;

    public MedicalRecordService(MedicalRecordRepository medicalRecordRepository,
                                AppointmentRepository appointmentRepository,
                                PrescriptionRepository prescriptionRepository,
                                DoctorRepository doctorRepository,
                                UserRepository userRepository,
                                FollowUpRepository followUpRepository) {
        this.medicalRecordRepository = medicalRecordRepository;
        this.appointmentRepository = appointmentRepository;
        this.prescriptionRepository = prescriptionRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.followUpRepository = followUpRepository;
    }

    public Appointment getAppointmentForConsultation(String doctorEmail, Long appointmentId) {
        User user = userRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Doctor profile missing"));

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));

        if (!appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("This appointment does not belong to you.");
        }
        
        // Allowed statuses to start consultation
        if (!appointment.getStatus().name().equals("CONFIRMED") && 
            !appointment.getStatus().name().equals("RESCHEDULED") && 
            !appointment.getStatus().name().equals("PENDING")) {
            throw new IllegalArgumentException("Only CONFIRMED or RESCHEDULED appointments can be completed.");
        }

        return appointment;
    }

    @Transactional
    public void completeConsultation(String doctorEmail, Long appointmentId, ConsultationRequest request) {
        User user = userRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Doctor profile missing"));

        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));

        if (!appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new AccessDeniedException("This appointment does not belong to you.");
        }

        // 1. Create Medical Record
        MedicalRecord record = new MedicalRecord();
        record.setPatient(appointment.getPatient());
        record.setDoctor(doctor);
        record.setAppointment(appointment);
        record.setVisitDate(request.getVisitDate() != null ? request.getVisitDate() : LocalDate.now());
        record.setProblem(request.getProblem());
        record.setAssessment(request.getAssessment());
        record.setDoctorRemarks(request.getDoctorRemarks());
        record.setCreatedAt(LocalDateTime.now());
        medicalRecordRepository.save(record);

        // 2. Save Prescriptions
        if (request.getPrescriptions() != null) {
            for (PrescriptionItem item : request.getPrescriptions()) {
                if (item.getMedicineName() != null && !item.getMedicineName().trim().isEmpty()) {
                    Prescription p = new Prescription();
                    p.setMedicalRecord(record);
                    p.setPatient(appointment.getPatient());
                    p.setDoctor(doctor);
                    p.setMedicineName(item.getMedicineName());
                    p.setDosage(item.getDosage());
                    p.setFrequency(item.getFrequency());
                    p.setDuration(item.getDuration());
                    p.setInstructions(item.getInstructions());
                    p.setCreatedAt(LocalDateTime.now());
                    prescriptionRepository.save(p);
                }
            }
        }

        // 3. Save Follow-up (Agar date di gayi hai)
        if (request.getFollowUpDate() != null) {
            FollowUp followUp = new FollowUp();
            followUp.setPatient(appointment.getPatient());
            followUp.setDoctor(doctor);
            followUp.setMedicalRecord(record);
            followUp.setRecommendedDate(request.getFollowUpDate());
            followUp.setInstructions(request.getFollowUpInstructions());
            followUp.setStatus(com.healthcare.healthcaremanagement.entity.enums.FollowUpStatus.UPCOMING);
            followUp.setUpdatedAt(LocalDateTime.now());
            followUpRepository.save(followUp);
        }

        // 4. Mark Appointment as COMPLETED
        appointment.setStatus(AppointmentStatus.COMPLETED);
        appointment.setUpdatedAt(LocalDateTime.now());
        appointmentRepository.save(appointment);
    }

    public List<MedicalRecord> getHistoryForDoctor(String doctorEmail, Long patientId) {
        User user = userRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new AccessDeniedException("Doctor profile missing"));

        // We should ideally check if doctor has access to this patient (e.g. via appointment), 
        // but for now returning records for the patient.
        return medicalRecordRepository.findByPatientIdOrderByVisitDateDesc(patientId);
    }
}