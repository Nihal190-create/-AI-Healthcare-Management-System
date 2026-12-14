package com.healthcare.healthcaremanagement.config;

import com.healthcare.healthcaremanagement.entity.Department;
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
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final UserRepository userRepository;
    private final PatientRepository patientRepository;
    private final DoctorRepository doctorRepository;
    private final ReceptionistRepository receptionistRepository;
    private final DepartmentRepository departmentRepository;
    private final PasswordEncoder passwordEncoder;

    public DataInitializer(UserRepository userRepository,
                           PatientRepository patientRepository,
                           DoctorRepository doctorRepository,
                           ReceptionistRepository receptionistRepository,
                           DepartmentRepository departmentRepository,
                           PasswordEncoder passwordEncoder) {
        this.userRepository = userRepository;
        this.patientRepository = patientRepository;
        this.doctorRepository = doctorRepository;
        this.receptionistRepository = receptionistRepository;
        this.departmentRepository = departmentRepository;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    public void run(String... args) {
        seedAdmin();
        Department dept = seedDepartment();
        seedDoctor(dept);
        seedReceptionist();
        seedPatient();
    }

    private void seedAdmin() {
        if (userRepository.existsByEmail("admin@healthcare.local")) return;

        User admin = new User();
        admin.setName("System Admin");
        admin.setEmail("admin@healthcare.local");
        admin.setPasswordHash(passwordEncoder.encode("Admin@123"));
        admin.setRole(Role.ADMIN);
        admin.setEnabled(true);
        userRepository.save(admin);
        log.warn(">>> DEMO ADMIN seeded: admin@healthcare.local / Admin@123");
    }

    private Department seedDepartment() {
        return departmentRepository.findByName("General Medicine").orElseGet(() -> {
            Department d = new Department();
            d.setName("General Medicine");
            d.setDescription("General outpatient care and primary consultations.");
            Department saved = departmentRepository.save(d);
            log.warn(">>> DEMO DEPARTMENT seeded: {}", saved.getName());
            return saved;
        });
    }

    private void seedDoctor(Department dept) {
        if (userRepository.existsByEmail("doctor@healthcare.local")) return;

        User user = new User();
        user.setName("Dr. Asha Verma");
        user.setEmail("doctor@healthcare.local");
        user.setPasswordHash(passwordEncoder.encode("Doctor@123"));
        user.setPhone("9000000001");
        user.setRole(Role.DOCTOR);
        user.setEnabled(true);
        userRepository.save(user);

        Doctor doctor = new Doctor();
        doctor.setUser(user);
        doctor.setSpecialization("General Medicine");
        doctor.setQualification("MBBS, MD");
        doctor.setExperience(8);
        doctor.setDepartment(dept);
        doctorRepository.save(doctor);

        log.warn(">>> DEMO DOCTOR seeded: doctor@healthcare.local / Doctor@123");
    }

    private void seedReceptionist() {
        if (userRepository.existsByEmail("reception@healthcare.local")) return;

        User user = new User();
        user.setName("Reception Desk");
        user.setEmail("reception@healthcare.local");
        user.setPasswordHash(passwordEncoder.encode("Reception@123"));
        user.setPhone("9000000002");
        user.setRole(Role.RECEPTIONIST);
        user.setEnabled(true);
        userRepository.save(user);

        Receptionist receptionist = new Receptionist();
        receptionist.setUser(user);
        receptionistRepository.save(receptionist);

        log.warn(">>> DEMO RECEPTIONIST seeded: reception@healthcare.local / Reception@123");
    }

    private void seedPatient() {
        if (userRepository.existsByEmail("patient@healthcare.local")) return;

        User user = new User();
        user.setName("Ravi Kumar");
        user.setEmail("patient@healthcare.local");
        user.setPasswordHash(passwordEncoder.encode("Patient@123"));
        user.setPhone("9000000003");
        user.setRole(Role.PATIENT);
        user.setEnabled(true);
        userRepository.save(user);

        Patient patient = new Patient();
        patient.setUser(user);
        patient.setGender("Male");
        patient.setBloodGroup("O+");
        patient.setMedicalConcern("Recurring seasonal cough");
        patientRepository.save(patient);

        log.warn(">>> DEMO PATIENT seeded: patient@healthcare.local / Patient@123");
    }
}