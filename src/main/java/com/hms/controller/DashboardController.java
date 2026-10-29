package com.hms.controller;

import com.hms.repository.PatientRepository;
import jakarta.servlet.http.HttpSession;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.LinkedHashMap;
import java.util.Map;

@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    private final PatientRepository patientRepository;

    public DashboardController(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @GetMapping("/stats")
    public ResponseEntity<Map<String, Object>> getStats(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !("admin".equals(user.get("role")) || "staff".equals(user.get("role")))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Staff access required"));
        }

        Map<String, Object> response = new LinkedHashMap<>();
        response.put("totalPatients", patientRepository.count());
        response.put("waiting", patientRepository.countByStatus("Waiting"));
        response.put("inTreatment", patientRepository.countByStatus("In Treatment"));
        response.put("discharged", patientRepository.countByStatus("Discharged"));
        response.put("recentPatients", patientRepository.findTop5ByOrderByAdmittedAtDesc());

        return ResponseEntity.ok(response);
    }
}