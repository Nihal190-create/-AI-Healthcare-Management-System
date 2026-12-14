package com.healthcare.healthcaremanagement.controller;

import com.healthcare.healthcaremanagement.dto.LoginRequest;
import com.healthcare.healthcaremanagement.dto.NewPasswordRequest;
import com.healthcare.healthcaremanagement.dto.OtpVerifyRequest;
import com.healthcare.healthcaremanagement.dto.PasswordResetRequest;
import com.healthcare.healthcaremanagement.dto.RegisterRequest;
import com.healthcare.healthcaremanagement.entity.User;
import com.healthcare.healthcaremanagement.repository.UserRepository;
import com.healthcare.healthcaremanagement.service.AuthService;
import com.healthcare.healthcaremanagement.service.OtpService;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.core.authority.SimpleGrantedAuthority;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.security.web.context.SecurityContextRepository;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PostMapping;

import java.util.List;

@Controller
public class AuthController {

    private final AuthService authService;
    private final OtpService otpService;
    private final UserRepository userRepository;
    private final SecurityContextRepository securityContextRepository;

    public AuthController(AuthService authService,
                          OtpService otpService,
                          UserRepository userRepository,
                          SecurityContextRepository securityContextRepository) {
        this.authService = authService;
        this.otpService = otpService;
        this.userRepository = userRepository;
        this.securityContextRepository = securityContextRepository;
    }

    @GetMapping("/")
    public String home() {
        return "redirect:/login";
    }

    @GetMapping("/login")
    public String loginPage(Model model) {
        model.addAttribute("loginRequest", new LoginRequest());
        return "auth/login";
    }

    @PostMapping("/login")
    public String login(@Valid @ModelAttribute("loginRequest") LoginRequest request,
                        BindingResult result,
                        HttpSession session,
                        Model model) {
        if (result.hasErrors()) {
            return "auth/login";
        }
        try {
            String email = authService.initiateLogin(request);
            session.setAttribute("pendingOtpEmail", email);
            session.setAttribute("pendingOtpRole", request.getRole());
            return "redirect:/otp-verify";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/login";
        }
    }

    @GetMapping("/otp-verify")
    public String otpPage(HttpSession session, Model model) {
        String email = (String) session.getAttribute("pendingOtpEmail");
        if (email == null) {
            return "redirect:/login";
        }
        model.addAttribute("otpVerifyRequest", new OtpVerifyRequest());
        model.addAttribute("email", email);
        return "auth/otp-verify";
    }

    @PostMapping("/otp-verify")
    public String verifyOtp(@Valid @ModelAttribute("otpVerifyRequest") OtpVerifyRequest request,
                            BindingResult result,
                            HttpSession session,
                            HttpServletRequest httpRequest,
                            HttpServletResponse httpResponse,
                            Model model) {
        String email = (String) session.getAttribute("pendingOtpEmail");
        if (email == null) {
            return "redirect:/login";
        }

        if (result.hasErrors()) {
            model.addAttribute("email", email);
            return "auth/otp-verify";
        }

        boolean valid = otpService.verifyOtp(email, request.getOtp());
        if (!valid) {
            model.addAttribute("error", "Invalid or expired OTP. Please try again.");
            model.addAttribute("email", email);
            return "auth/otp-verify";
        }

        User user = userRepository.findByEmail(email)
                .orElseThrow(() -> new IllegalStateException("User not found"));

        session.invalidate();
        HttpSession newSession = httpRequest.getSession(true);

        UsernamePasswordAuthenticationToken auth =
                new UsernamePasswordAuthenticationToken(
                        user.getEmail(),
                        null,
                        List.of(new SimpleGrantedAuthority("ROLE_" + user.getRole().name()))
                );

        SecurityContext context = SecurityContextHolder.createEmptyContext();
        context.setAuthentication(auth);
        SecurityContextHolder.setContext(context);
        securityContextRepository.saveContext(context, httpRequest, httpResponse);

        newSession.setAttribute("authenticatedEmail", user.getEmail());
        newSession.setAttribute("authenticatedRole", user.getRole().name());

        return "redirect:/" + user.getRole().name().toLowerCase() + "/dashboard";
    }

    @GetMapping("/register")
    public String registerPage(Model model) {
        model.addAttribute("registerRequest", new RegisterRequest());
        return "auth/register";
    }

    @PostMapping("/register")
    public String register(@Valid @ModelAttribute("registerRequest") RegisterRequest request,
                           BindingResult result,
                           Model model) {
        if (result.hasErrors()) {
            return "auth/register";
        }
        try {
            authService.registerPatient(request);
            return "redirect:/login?registered=true";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/register";
        }
    }

    // ===== Forgot Password flow =====

    @GetMapping("/forgot-password")
    public String forgotPasswordPage(Model model) {
        model.addAttribute("passwordResetRequest", new PasswordResetRequest());
        return "auth/forgot-password";
    }

    @PostMapping("/forgot-password")
    public String forgotPassword(@Valid @ModelAttribute("passwordResetRequest") PasswordResetRequest request,
                                 BindingResult result,
                                 HttpSession session,
                                 Model model) {
        if (result.hasErrors()) {
            return "auth/forgot-password";
        }
        try {
            String email = authService.initiatePasswordReset(request.getEmail());
            session.setAttribute("passwordResetEmail", email);
            return "redirect:/forgot-password/verify";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/forgot-password";
        }
    }

    @GetMapping("/forgot-password/verify")
    public String forgotPasswordVerifyPage(HttpSession session, Model model) {
        String email = (String) session.getAttribute("passwordResetEmail");
        if (email == null) {
            return "redirect:/forgot-password";
        }
        model.addAttribute("otpVerifyRequest", new OtpVerifyRequest());
        model.addAttribute("email", email);
        return "auth/forgot-password-verify";
    }

    @PostMapping("/forgot-password/verify")
    public String verifyPasswordResetOtp(@Valid @ModelAttribute("otpVerifyRequest") OtpVerifyRequest request,
                                         BindingResult result,
                                         HttpSession session,
                                         Model model) {
        String email = (String) session.getAttribute("passwordResetEmail");
        if (email == null) {
            return "redirect:/forgot-password";
        }

        if (result.hasErrors()) {
            model.addAttribute("email", email);
            return "auth/forgot-password-verify";
        }

        boolean valid = otpService.verifyOtp(email, request.getOtp());
        if (!valid) {
            model.addAttribute("error", "Invalid or expired OTP. Please try again.");
            model.addAttribute("email", email);
            return "auth/forgot-password-verify";
        }

        session.setAttribute("passwordResetVerifiedEmail", email);
        session.removeAttribute("passwordResetEmail");
        return "redirect:/forgot-password/reset";
    }

    @GetMapping("/forgot-password/reset")
    public String resetPasswordPage(HttpSession session, Model model) {
        String email = (String) session.getAttribute("passwordResetVerifiedEmail");
        if (email == null) {
            return "redirect:/forgot-password";
        }
        model.addAttribute("newPasswordRequest", new NewPasswordRequest());
        return "auth/forgot-password-reset";
    }

    @PostMapping("/forgot-password/reset")
    public String resetPassword(@Valid @ModelAttribute("newPasswordRequest") NewPasswordRequest request,
                                BindingResult result,
                                HttpSession session,
                                Model model) {
        String email = (String) session.getAttribute("passwordResetVerifiedEmail");
        if (email == null) {
            return "redirect:/forgot-password";
        }

        if (result.hasErrors()) {
            return "auth/forgot-password-reset";
        }

        if (!request.getNewPassword().equals(request.getConfirmPassword())) {
            model.addAttribute("error", "Passwords do not match");
            return "auth/forgot-password-reset";
        }

        try {
            authService.resetPassword(email, request.getNewPassword());
            session.removeAttribute("passwordResetVerifiedEmail");
            return "redirect:/login?passwordReset=true";
        } catch (IllegalArgumentException e) {
            model.addAttribute("error", e.getMessage());
            return "auth/forgot-password-reset";
        }
    }
}