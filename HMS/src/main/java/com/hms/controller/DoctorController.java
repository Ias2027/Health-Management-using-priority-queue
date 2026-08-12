package com.hms.controller;

import com.hms.dto.DoctorRequest;
import com.hms.model.Doctor;
import com.hms.service.DoctorService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/doctors")
public class DoctorController {

    private final DoctorService doctorService;

    public DoctorController(DoctorService doctorService) {
        this.doctorService = doctorService;
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getDoctors(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }
        return ResponseEntity.ok(Map.of("doctors", doctorService.getAllDoctors()));
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createDoctor(@Valid @RequestBody DoctorRequest request, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !"admin".equals(user.get("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        Doctor savedDoctor = doctorService.createDoctor(request);
        return ResponseEntity.ok(Map.of("success", true, "doctor", savedDoctor));
    }

    @PutMapping("/{id}")
    public ResponseEntity<Map<String, Object>> updateDoctor(@PathVariable Long id, @Valid @RequestBody DoctorRequest request, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !"admin".equals(user.get("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        doctorService.updateDoctor(id, request);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteDoctor(@PathVariable Long id, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !"admin".equals(user.get("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        doctorService.deleteDoctor(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
