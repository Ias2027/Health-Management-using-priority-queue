package com.hms.controller;

import com.hms.dto.LoginRequest;
import com.hms.dto.SendOtpRequest;
import com.hms.dto.VerifyOtpRequest;
import com.hms.model.User;
import com.hms.service.AuthService;
import com.hms.service.OtpProvider;
import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;
import java.security.SecureRandom;
import java.time.Instant;
import org.springframework.beans.factory.ObjectProvider;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.security.web.csrf.CsrfToken;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;
    private final ObjectProvider<OtpProvider> otpProvider;

    public AuthController(AuthService authService, ObjectProvider<OtpProvider> otpProvider) {
        this.authService = authService;
        this.otpProvider = otpProvider;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request, HttpSession session, HttpServletRequest servletRequest) {
        User user = authService.authenticateAdmin(request.getUsername(), request.getPassword());
        if (user == null) {
            return ResponseEntity.ok(Map.of("success", false, "message", "Invalid username or password"));
        }
        
        Map<String, Object> sessionMap = new HashMap<>();
        sessionMap.put("id", user.getId());
        sessionMap.put("username", user.getUsername());
        sessionMap.put("fullName", user.getFullName());
        sessionMap.put("role", user.getRole());
        
        servletRequest.changeSessionId();
        session.setAttribute("user", sessionMap);
        
        return ResponseEntity.ok(Map.of("success", true, "user", sessionMap));
    }

    @PostMapping("/guest/send-otp")
    public ResponseEntity<Map<String, Object>> sendGuestOtp(@Valid @RequestBody SendOtpRequest body, HttpSession session) {
        OtpProvider provider = otpProvider.getIfAvailable();
        if (provider == null) return ResponseEntity.status(503).body(Map.of("success", false, "message", "Phone verification is not configured"));
        String name = body.getName().trim();
        String phone = body.getPhone().trim();
        Object lastSentValue = session.getAttribute("guestOtpSentAt");
        if (lastSentValue instanceof Long lastSent && Instant.now().getEpochSecond() - lastSent < 30) {
            return ResponseEntity.status(429).body(Map.of("success", false, "message", "Wait before requesting another verification code"));
        }
        String otp = String.format("%06d", new SecureRandom().nextInt(1_000_000));
        provider.send(phone, otp);
        session.setAttribute("guestOtp", BCrypt.hashpw(otp, BCrypt.gensalt(10)));
        session.setAttribute("guestOtpPhone", phone);
        session.setAttribute("guestOtpName", name);
        session.setAttribute("guestOtpExpires", Instant.now().getEpochSecond() + 300);
        session.setAttribute("guestOtpAttempts", 0);
        session.setAttribute("guestOtpSentAt", Instant.now().getEpochSecond());
        if (provider.isLocalDevelopmentMock()) {
            return ResponseEntity.ok(Map.of("success", true, "message", "Local mock verification code generated (valid for 5 minutes).", "developmentCode", otp));
        }
        return ResponseEntity.ok(Map.of("success", true, "message", "Verification code sent."));
    }

    @PostMapping("/guest/verify-otp")
    public ResponseEntity<Map<String, Object>> verifyGuestOtp(@Valid @RequestBody VerifyOtpRequest body, HttpSession session, HttpServletRequest request) {
        String name = body.getName().trim();
        String phone = body.getPhone().trim();
        String otp = body.getOtp().trim();
        Object attemptsValue = session.getAttribute("guestOtpAttempts");
        int attempts = attemptsValue instanceof Integer ? (Integer) attemptsValue : 0;
        Object expiryValue = session.getAttribute("guestOtpExpires");
        boolean valid = session.getAttribute("guestOtp") != null
                && session.getAttribute("guestOtp") instanceof String otpHash
                && BCrypt.checkpw(otp, otpHash)
                && phone.equals(session.getAttribute("guestOtpPhone"))
                && name.equals(session.getAttribute("guestOtpName"))
                && expiryValue instanceof Long
                && Instant.now().getEpochSecond() <= (Long) expiryValue
                && attempts < 5;
        if (!valid) {
            session.setAttribute("guestOtpAttempts", attempts + 1);
            return ResponseEntity.status(400).body(Map.of("success", false, "message", "Invalid or expired code. Check the code and request a new one if needed."));
        }
        session.removeAttribute("guestOtp");
        session.removeAttribute("guestOtpExpires");
        session.removeAttribute("guestOtpAttempts");
        session.removeAttribute("guestOtpSentAt");
        request.changeSessionId();
        Map<String, Object> sessionMap = authService.createGuestSession(name, phone);
        session.setAttribute("user", sessionMap);
        return ResponseEntity.ok(Map.of("success", true, "user", sessionMap));
    }

    @PostMapping("/logout")
    public ResponseEntity<Map<String, Object>> logout(HttpSession session) {
        session.invalidate();
        return ResponseEntity.ok(Map.of("success", true));
    }

    @GetMapping("/status")
    public ResponseEntity<Map<String, Object>> status(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        
        Map<String, Object> response = new HashMap<>();
        if (user != null) {
            response.put("loggedIn", true);
            response.put("user", user);
        } else {
            response.put("loggedIn", false);
            response.put("user", null);
        }
        return ResponseEntity.ok(response);
    }

    @GetMapping("/csrf")
    public Map<String, String> csrf(CsrfToken token) {
        return Map.of("token", token.getToken());
    }
}