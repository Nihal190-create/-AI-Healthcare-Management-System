package com.healthcare.healthcaremanagement.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.stereotype.Service;

@Service
public class EmailService {

    private static final Logger log = LoggerFactory.getLogger(EmailService.class);

    private final JavaMailSender mailSender;
    private final String fromAddress;
    private final boolean devMode;

    public EmailService(JavaMailSender mailSender,
                        @Value("${app.mail.from:no-reply@healthcare.local}") String fromAddress,
                        @Value("${app.mail.dev-mode:true}") boolean devMode) {
        this.mailSender = mailSender;
        this.fromAddress = fromAddress;
        this.devMode = devMode;
    }

    public void sendOtpEmail(String toEmail, String otpCode) {
        if (devMode) {
            log.warn("========================================================");
            log.warn("DEVELOPMENT MODE: OTP for {} is: {}", toEmail, otpCode);
            log.warn("Configure app.mail.dev-mode=false and SMTP to send real emails");
            log.warn("========================================================");
            return;
        }

        try {
            SimpleMailMessage message = new SimpleMailMessage();
            message.setFrom(fromAddress);
            message.setTo(toEmail);
            message.setSubject("Healthcare Management - Your Login OTP");
            message.setText("Your OTP is: " + otpCode + "\n\nThis OTP expires in 5 minutes.\n\n"
                    + "If you did not request this, please ignore this email.");
            mailSender.send(message);
            log.info("OTP email sent to {}", toEmail);
        } catch (Exception e) {
            log.error("Failed to send OTP email to {}: {}", toEmail, e.getMessage());
        }
    }
}