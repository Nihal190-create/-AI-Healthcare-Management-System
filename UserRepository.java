package com.healthcare.healthcaremanagement.repository;

import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.entity.enums.Role;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email);
    boolean existsByEmail(String email);
    long countByRole(Role role);
}