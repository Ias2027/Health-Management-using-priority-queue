package com.hms.controller;

import com.hms.dto.GuestRequest;
import com.hms.dto.LoginRequest;
import com.hms.model.User;
import com.hms.service.AuthService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/login")
    public ResponseEntity<Map<String, Object>> login(@Valid @RequestBody LoginRequest request, HttpSession session) {
        User user = authService.authenticateAdmin(request.getUsername(), request.getPassword());
        if (user == null) {
            return ResponseEntity.ok(Map.of("success", false, "message", "Invalid username or password"));
        }
        
        Map<String, Object> sessionMap = new HashMap<>();
        sessionMap.put("id", user.getId());
        sessionMap.put("username", user.getUsername());
        sessionMap.put("fullName", user.getFullName());
        sessionMap.put("role", user.getRole());
        
        session.setAttribute("user", sessionMap);
        
        return ResponseEntity.ok(Map.of("success", true, "user", sessionMap));
    }

    @PostMapping("/guest")
    public ResponseEntity<Map<String, Object>> guest(@Valid @RequestBody GuestRequest request, HttpSession session) {
        Map<String, Object> sessionMap = authService.createGuestSession(request.getName());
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
}
