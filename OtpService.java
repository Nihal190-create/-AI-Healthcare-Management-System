package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.entity.OtpToken;
import com.healthcare.healthcaremanagement.repository.OtpTokenRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.security.SecureRandom;
import java.time.LocalDateTime;

@Service
public class OtpService {

    private static final int OTP_LENGTH = 6;
    private static final int EXPIRY_MINUTES = 5;
    private static final int MAX_ATTEMPTS = 5;

    private final OtpTokenRepository otpTokenRepository;
    private final SecureRandom secureRandom = new SecureRandom();

    public OtpService(OtpTokenRepository otpTokenRepository) {
        this.otpTokenRepository = otpTokenRepository;
    }

    @Transactional
    public String generateOtp(String email) {
        // Delete previous unused OTPs for this email
        otpTokenRepository.deleteByEmail(email);

        String code = String.format("%06d", secureRandom.nextInt(1_000_000));

        OtpToken token = new OtpToken();
        token.setEmail(email);
        token.setOtpCode(code);
        token.setExpiresAt(LocalDateTime.now().plusMinutes(EXPIRY_MINUTES));
        token.setUsed(false);
        token.setAttemptCount(0);
        otpTokenRepository.save(token);

        return code;
    }

    @Transactional
    public boolean verifyOtp(String email, String enteredCode) {
        OtpToken token = otpTokenRepository
                .findFirstByEmailAndUsedFalseOrderByCreatedAtDesc(email)
                .orElse(null);

        if (token == null) {
            return false;
        }

        if (token.getExpiresAt().isBefore(LocalDateTime.now())) {
            token.setUsed(true);
            otpTokenRepository.save(token);
            return false;
        }

        if (token.getAttemptCount() >= MAX_ATTEMPTS) {
            token.setUsed(true);
            otpTokenRepository.save(token);
            return false;
        }

        token.setAttemptCount(token.getAttemptCount() + 1);

        if (token.getOtpCode().equals(enteredCode)) {
            token.setUsed(true);
            otpTokenRepository.save(token);
            return true;
        }

        otpTokenRepository.save(token);
        return false;
    }
}