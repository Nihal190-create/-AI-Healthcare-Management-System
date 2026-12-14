package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.web.bind.annotation.GetMapping;

import java.util.List;

@Controller
public class DashboardController {

    private static final Logger log = LoggerFactory.getLogger(DashboardController.class);

    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    public DashboardController(UserRepository userRepository,
                               SecurityContextRepository securityContextRepository) {
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/dashboard")
    public String dashboard(HttpSession session,
                            HttpServletRequest request,
                            HttpServletResponse response) {
        log.info("=== /dashboard hit ===");
        log.info("Session ID: {}", session.getId());
        log.info("Session attrs: pendingEmail={}, otpVerifiedEmail={}",
                 session.getAttribute("pendingOtpEmail"),
                 session.getAttribute("otpVerifiedEmail"));

        String verifiedEmail = (String) session.getAttribute("otpVerifiedEmail");

        if (verifiedEmail != null) {
            session.removeAttribute("otpVerifiedEmail");

            User user = userRepository.findByEmail(verifiedEmail)
                    .orElseThrow(() -> new IllegalStateException("User not found"));

            Authentication auth = new UsernamePasswordAuthenticationToken(
                    verifiedEmail,
                    null,
                    List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
            );

            SecurityContext context = SecurityContextHolder.createEmptyContext();
            context.setAuthentication(auth);
            SecurityContextHolder.setContext(context);
            securityContextRepository.saveContext(context, request, response);

            log.info("Saved SecurityContext for {} with ROLE_{}", verifiedEmail, user.getRole().name());
            log.info("Redirecting to /{}/dashboard", user.getRole().name().toLowerCase());

            return "redirect:/" + user.getRole().name().toLowerCase() + "/dashboard";
        }

        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        log.info("No pending OTP. Existing auth: {}", auth);

        if (auth != null && auth.isAuthenticated() && !auth.getPrincipal().equals("anonymousUser")) {
            String email = auth.getName();
            User user = userRepository.findByEmail(email)
                    .orElseThrow(() -> new IllegalStateException("User not found"));
            log.info("Already authenticated as {} ROLE_{}, redirecting",
                     email, user.getRole().name());
            return "redirect:/" + user.getRole().name().toLowerCase() + "/dashboard";
        }

        log.warn("No authenticated user, redirecting to /login");
        return "redirect:/login";
    }
}