package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.dto.BookAppointmentRequest;
import com.healthcare.healthcaremanagement.dto.RescheduleRequest;
import com.healthcare.healthcaremanagement.entity.Appointment;
import com.healthcare.healthcaremanagement.entity.Doctor;
import com.healthcare.healthcaremanagement.entity.Patient;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.entity.enums.AppointmentStatus;
import com.healthcare.healthcaremanagement.repository.AppointmentRepository;
import com.healthcare.healthcaremanagement.repository.DoctorRepository;
import com.healthcare.healthcaremanagement.repository.PatientRepository;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class AppointmentService {

    private static final List<AppointmentStatus> ACTIVE_STATUSES =
            List.of(AppointmentStatus.PENDING,
                    AppointmentStatus.CONFIRMED,
                    AppointmentStatus.RESCHEDULED);

    private final AppointmentRepository appointmentRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public AppointmentService(AppointmentRepository appointmentRepository,
                              PatientRepository patientRepository,
                              DoctorRepository doctorRepository,
                              UserRepository userRepository) {
        this.appointmentRepository = appointmentRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    private Patient resolvePatient(String patientEmail) {
        User user = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Patient profile not found"));
    }

    // ================= PHASE 5 ADDITION START =================
    private Doctor resolveDoctor(String doctorEmail) {
        User user = userRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor profile not found"));
    }

    public List<Appointment> listForDoctor(String doctorEmail) {
        Doctor doctor = resolveDoctor(doctorEmail);
        return appointmentRepository.findByDoctorIdOrderByAppointmentDateDesc(doctor.getId());
    }
    // ================= PHASE 5 ADDITION END =================

    @Transactional
    public Appointment bookAppointment(String patientEmail, BookAppointmentRequest request) {
        Patient patient = resolvePatient(patientEmail);

        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor not found"));

        boolean conflict = appointmentRepository
                .existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIn(
                        doctor.getId(),
                        request.getAppointmentDate(),
                        request.getAppointmentTime(),
                        ACTIVE_STATUSES
                );
        if (conflict) {
            throw new IllegalArgumentException(
                    "This doctor already has an active appointment at the selected time. " +
                    "Please choose a different time.");
        }

        Appointment appointment = new Appointment();
        appointment.setPatient(patient);
        appointment.setDoctor(doctor);
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setReason(request.getReason());
        appointment.setStatus(AppointmentStatus.PENDING);

        return appointmentRepository.save(appointment);
    }

    public List<Appointment> listForPatient(String patientEmail) {
        Patient patient = resolvePatient(patientEmail);
        return appointmentRepository.findByPatientIdOrderByAppointmentDateDesc(patient.getId());
    }

    public List<Appointment> listAll() {
        return appointmentRepository.findAllByOrderByAppointmentDateDescAppointmentTimeDesc();
    }

    @Transactional
    public Appointment confirm(Long appointmentId) {
        Appointment appointment = getById(appointmentId);
        if (appointment.getStatus() != AppointmentStatus.PENDING) {
            throw new IllegalArgumentException("Only PENDING appointments can be confirmed.");
        }
        appointment.setStatus(AppointmentStatus.CONFIRMED);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment cancel(Long appointmentId) {
        Appointment appointment = getById(appointmentId);
        if (appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException("Completed appointments cannot be cancelled.");
        }
        if (appointment.getStatus() == AppointmentStatus.CANCELLED) {
            throw new IllegalArgumentException("Appointment is already cancelled.");
        }
        appointment.setStatus(AppointmentStatus.CANCELLED);
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment reschedule(Long appointmentId, RescheduleRequest request) {
        Appointment appointment = getById(appointmentId);
        if (appointment.getStatus() == AppointmentStatus.CANCELLED
                || appointment.getStatus() == AppointmentStatus.COMPLETED) {
            throw new IllegalArgumentException(
                    "Only pending or confirmed appointments can be rescheduled.");
        }

        boolean conflict = appointmentRepository
                .existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatusIn(
                        appointment.getDoctor().getId(),
                        request.getNewDate(),
                        request.getNewTime(),
                        ACTIVE_STATUSES
                );
        if (conflict) {
            throw new IllegalArgumentException(
                    "This doctor already has an appointment at the new time. " +
                    "Please choose a different time.");
        }

        appointment.setAppointmentDate(request.getNewDate());
        appointment.setAppointmentTime(request.getNewTime());
        appointment.setStatus(AppointmentStatus.RESCHEDULED);
        return appointmentRepository.save(appointment);
    }

    public Appointment getById(Long id) {
        return appointmentRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Appointment not found"));
    }
}