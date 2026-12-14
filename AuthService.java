package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.dto.CreateStaffRequest;
import com.healthcare.healthcaremanagement.dto.LoginRequest;
import com.healthcare.healthcaremanagement.dto.RegisterRequest;
import com.healthcare.healthcaremanagement.entity.Doctor;
import com.healthcare.healthcaremanagement.entity.Patient;
import com.healthcare.healthcaremanagement.entity.Receptionist;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.entity.enums.Role;
import com.healthcare.healthcaremanagement.repository.DepartmentRepository;
import com.healthcare.healthcaremanagement.repository.DoctorRepository;
import com.healthcare.healthcaremanagement.repository.PatientRepository;
import com.healthcare.healthcaremanagement.repository.ReceptionistRepository;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AuthService {

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final ReceptionistRepository receptionistRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;
    private final OtpService otpService;
    private final EmailService emailService;

    public AuthService(UserRepository userRepository,
                       PatientRepository patientRepository,
                       DoctorRepository doctorRepository,
                       ReceptionistRepository receptionistRepository,
                       DepartmentRepository departmentRepository,
                       PasswordEncoder passwordEncoder,
                       OtpService otpService,
                       EmailService emailService) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.receptionistRepository = receptionistRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
        this.otpService = otpService;
        this.emailService = emailService;
    }

    @Transactional
    public void registerPatient(RegisterRequest request) {
        if (!request.getPassword().equals(request.getConfirmPassword())) {
            throw new IllegalArgumentException("Passwords do not match");
        }
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(Role.PATIENT);
        user.setEnabled(true);
        userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patientRepository.save(patient);
    }

    public String initiateLogin(LoginRequest request) {
        User user = userRepository.findByEmail(request.getEmail())
                .orElseThrow(() -> new IllegalArgumentException("Invalid email or password"));

        if (!passwordEncoder.matches(request.getPassword(), user.getPasswordHash())) {
            throw new IllegalArgumentException("Invalid email or password");
        }

        if (!user.getEnabled()) {
            throw new IllegalArgumentException("Account is disabled. Please contact administrator.");
        }

        if (!user.getRole().name().equals(request.getRole())) {
            throw new IllegalArgumentException(
                "Invalid role selected. This account is registered as " + user.getRole().name()
                + ". Please select the correct role.");
        }

        String otp = otpService.generateOtp(user.getEmail());
        emailService.sendOtpEmail(user.getEmail(), otp);
        return user.getEmail();
    }

    @Transactional
    public void createStaff(CreateStaffRequest request) {
        if (userRepository.existsByEmail(request.getEmail())) {
            throw new IllegalArgumentException("Email already registered");
        }

        Role role = Role.valueOf(request.getRole());

        User user = new User();
        user.setName(request.getName());
        user.setEmail(request.getEmail());
        user.setPasswordHash(passwordEncoder.encode(request.getPassword()));
        user.setPhone(request.getPhone());
        user.setRole(role);
        user.setEnabled(true);
        userRepository.save(user);

        if (role == Role.DOCTOR) {
            Doctor doctor = new Doctor();
            doctor.setUser(user);
            doctor.setSpecialization(request.getSpecialization());
            doctor.setQualification(request.getQualification());
            doctor.setExperience(request.getExperience());
            if (request.getDepartmentId() != null) {
                departmentRepository.findById(request.getDepartmentId())
                        .ifPresent(doctor::setDepartment);
            }
            doctorRepository.save(doctor);
        } else if (role == Role.RECEPTIONIST) {
            Receptionist receptionist = new Receptionist();
            receptionist.setUser(user);
            receptionistRepository.save(receptionist);
        }
    }

    @Transactional
    public String initiatePasswordReset(String email) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("No account found with this email"));

        if (user.getRole() != Role.PATIENT) {
            throw new IllegalArgumentException(
                    "Password reset is available for patient accounts only. " +
                    "Please contact the administrator.");
        }

        if (!user.getEnabled()) {
            throw new IllegalArgumentException("Account is disabled. Please contact administrator.");
        }

        String otp = otpService.generateOtp(user.getEmail());
        emailService.sendOtpEmail(user.getEmail(), otp);
        return user.getEmail();
    }

    @Transactional
    public void resetPassword(String email, String newPassword) {
        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalArgumentException("User not found"));

        if (user.getRole() != Role.PATIENT) {
            throw new IllegalArgumentException("Password reset is available for patient accounts only.");
        }

        if (newPassword == null || newPassword.length() < 6) {
            throw new IllegalArgumentException("Password must be at least 6 characters");
        }

        user.setPasswordHash(passwordEncoder.encode(newPassword));
        userRepository.save(user);
    }
}