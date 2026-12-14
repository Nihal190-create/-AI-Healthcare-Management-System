package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.entity.Doctor;
import com.healthcare.healthcaremanagement.entity.MedicalImage;
import com.healthcare.healthcaremanagement.entity.Patient;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.entity.enums.AiStatus;
import com.healthcare.healthcaremanagement.repository.AppointmentRepository;
import com.healthcare.healthcaremanagement.repository.DoctorRepository;
import com.healthcare.healthcaremanagement.repository.MedicalImageRepository;
import com.healthcare.healthcaremanagement.repository.PatientRepository;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

@Service
public class MedicalImageService {

    private static final Logger log = LoggerFactory.getLogger(MedicalImageService.class);
    private static final String SUBFOLDER = "medical-images";

    private final FileStorageService fileStorageService;
    private final MedicalImageRepository medicalImageRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;
    private final AppointmentRepository appointmentRepository;

    public MedicalImageService(FileStorageService fileStorageService,
                               MedicalImageRepository medicalImageRepository,
                               PatientRepository patientRepository,
                               DoctorRepository doctorRepository,
                               UserRepository userRepository,
                               AppointmentRepository appointmentRepository) {
        this.fileStorageService = fileStorageService;
        this.medicalImageRepository = medicalImageRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
        this.appointmentRepository = appointmentRepository;
    }

    private Patient resolvePatient(String patientEmail) {
        User user = userRepository.findByEmail(patientEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return patientRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Patient profile not found"));
    }

    private Doctor resolveDoctor(String doctorEmail) {
        User user = userRepository.findByEmail(doctorEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));
        return doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new IllegalArgumentException("Doctor profile not found"));
    }

    @Transactional
    public MedicalImage upload(String patientEmail, MultipartFile file) {
        Patient patient = resolvePatient(patientEmail);

        String relativePath = fileStorageService.store(file, SUBFOLDER);

        try {
            MedicalImage img = new MedicalImage();
            img.setPatient(patient);
            img.setMedicalRecord(null);
            img.setFileName(file.getOriginalFilename() == null ? "upload" : file.getOriginalFilename());
            img.setFileType(file.getContentType());
            img.setFilePath(relativePath);
            img.setAiStatus(AiStatus.PENDING);
            return medicalImageRepository.save(img);
        } catch (RuntimeException e) {
            fileStorageService.delete(relativePath);
            log.error("Rolled back upload after DB failure: {}", e.getMessage(), e);
            throw new IllegalStateException("Could not save image metadata. Please try again.", e);
        }
    }

    public List<MedicalImage> listForPatient(String patientEmail) {
        Patient patient = resolvePatient(patientEmail);
        return medicalImageRepository.findByPatientIdOrderByUploadedAtDesc(patient.getId());
    }

    public MedicalImage getByIdForPatient(String patientEmail, Long id) {
        Patient patient = resolvePatient(patientEmail);
        MedicalImage img = medicalImageRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Image not found"));
        if (!img.getPatient().getId().equals(patient.getId())) {
            throw new IllegalArgumentException("Image not found");
        }
        return img;
    }

    public record AuthorizedImage(MedicalImage image, Path path) {}

    @Transactional(readOnly = true)
    public AuthorizedImage getAuthorizedImage(String userEmail, Long imageId) {
        User user = userRepository.findByEmail(userEmail)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        MedicalImage image = medicalImageRepository.findById(imageId)
                .orElseThrow(() -> new IllegalArgumentException("Image not found"));

        switch (user.getRole()) {
            case PATIENT -> {
                Patient patient = patientRepository.findByUserId(user.getId())
                        .orElseThrow(() -> new AccessDeniedException("Patient profile missing"));
                if (!image.getPatient().getId().equals(patient.getId())) {
                    throw new AccessDeniedException("You cannot access this image.");
                }
            }
            case DOCTOR -> {
                Doctor doctor = doctorRepository.findByUserId(user.getId())
                        .orElseThrow(() -> new AccessDeniedException("Doctor profile missing"));
                boolean hasAppointment = !appointmentRepository
                        .findByDoctorIdAndPatientId(doctor.getId(), image.getPatient().getId())
                        .isEmpty();
                if (!hasAppointment) {
                    throw new AccessDeniedException("You do not have an appointment with this patient.");
                }
            }
            default -> throw new AccessDeniedException("Your role is not permitted to access medical images.");
        }

        Path path = fileStorageService.resolve(image.getFilePath());
        return new AuthorizedImage(image, path);
    }

    public List<MedicalImage> listForDoctorViewingPatient(String doctorEmail, Long patientId) {
        Doctor doctor = resolveDoctor(doctorEmail);
        boolean hasAppointment = !appointmentRepository
                .findByDoctorIdAndPatientId(doctor.getId(), patientId)
                .isEmpty();
        if (!hasAppointment) {
            throw new AccessDeniedException("You do not have permission to view this patient's images.");
        }
        return medicalImageRepository.findByPatientIdOrderByUploadedAtDesc(patientId);
    }

    @Transactional
    void markAiStatus(Long imageId, AiStatus newStatus) {
        medicalImageRepository.findById(imageId).ifPresent(img -> {
            img.setAiStatus(newStatus);
            medicalImageRepository.save(img);
        });
    }

    public byte[] readImageBytesForScreening(String patientEmail, Long imageId) {
        MedicalImage img = getByIdForPatient(patientEmail, imageId);
        Path path = fileStorageService.resolve(img.getFilePath());
        
        // FIX: Check if file exists before reading
        if (!Files.exists(path)) {
            throw new IllegalStateException("Image file is missing from the server. Please upload a new image.");
        }

        try {
            return Files.readAllBytes(path);
        } catch (IOException e) {
            throw new IllegalStateException("Could not read image file from storage.", e);
        }
    }
}