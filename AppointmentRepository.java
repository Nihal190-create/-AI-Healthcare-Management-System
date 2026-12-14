package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.Appointment;
import com.healthcare.healthcaremanagement.entity.enums.AppointmentStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    List<Appointment> findByPatientIdOrderByAppointmentDateDesc(Long patientId);

    List<Appointment> findByDoctorIdOrderByAppointmentDateDesc(Long doctorId);

    List<Appointment> findByStatus(AppointmentStatus status);

    List<Appointment> findByDoctorIdAndAppointmentDate(Long doctorId, LocalDate date);

    List<Appointment> findAllByOrderByAppointmentDateDescAppointmentTimeDesc();

    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIn(
            Long doctorId,
            LocalDate date,
            LocalTime time,
            List<AppointmentStatus> statuses
    );

    // ===== PHASE 5B ADDITION =====
    List<Appointment> findByDoctorIdAndPatientId(Long doctorId, Long patientId);
}