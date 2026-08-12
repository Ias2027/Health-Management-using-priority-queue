package com.hms.controller;

import com.hms.dto.PatientRequest;
import com.hms.service.PatientService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/patients")
public class PatientController {

    private final PatientService patientService;

    public PatientController(PatientService patientService) {
        this.patientService = patientService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createPatient(@Valid @RequestBody PatientRequest request, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }

        String guestSessionId = ("guest".equals(user.get("role")) && user.get("guestId") != null) ? user.get("guestId").toString() : null;
        Map<String, Object> result = patientService.createPatient(request, guestSessionId);
        
        return ResponseEntity.ok(Map.of("success", true, "patient", result.get("patient"), "queuePosition", result.get("queuePosition")));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getPatients(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }

        return ResponseEntity.ok(Map.of("patients", patientService.getAllPatientsSorted()));
    }

    @GetMapping("/search")
    public ResponseEntity<Map<String, Object>> searchPatients(@RequestParam String q, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }

        return ResponseEntity.ok(Map.of("patients", patientService.searchPatients(q)));
    }

    @GetMapping("/my-position")
    public ResponseEntity<Map<String, Object>> myPosition(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }
        if (!"guest".equals(user.get("role"))) {
            return ResponseEntity.ok(Map.of("success", false, "message", "Only available for guests"));
        }

        String guestId = (String) user.get("guestId");
        Map<String, Object> positionData = patientService.getQueuePosition(guestId);

        return ResponseEntity.ok(positionData);
    }

    @PutMapping("/{id}/discharge")
    public ResponseEntity<Map<String, Object>> dischargePatient(@PathVariable Long id, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !"admin".equals(user.get("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        patientService.dischargePatient(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/{id}/treat")
    public ResponseEntity<Map<String, Object>> treatPatient(@PathVariable Long id, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !"admin".equals(user.get("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        patientService.treatPatient(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
