package com.hms.controller;

import com.hms.dto.AppointmentRequest;
import com.hms.service.AppointmentService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.Map;

@RestController
@RequestMapping("/api/appointments")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @PostMapping
    public ResponseEntity<Map<String, Object>> createAppointment(@Valid @RequestBody AppointmentRequest request, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }

        String role = String.valueOf(user.get("role"));
        if (!"guest".equals(role) && !"admin".equals(role) && !"staff".equals(role)) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", "Booking is not permitted"));
        }
        String guestSessionId = ("guest".equals(role) && user.get("guestId") != null) ? user.get("guestId").toString() : null;
        Long patientRecordId = user.get("patientId") == null ? null : Long.valueOf(user.get("patientId").toString());
        if ("guest".equals(role) && patientRecordId == null) {
            patientRecordId = appointmentService.findPatientIdByPhone(String.valueOf(user.get("phone")));
            if (patientRecordId == null) {
                return ResponseEntity.status(HttpStatus.CONFLICT).body(Map.of("success", false, "message", "Register your patient profile before booking"));
            }
            user.put("patientId", patientRecordId);
        }
        
        Map<String, Object> appointmentData = appointmentService.createAppointment(request, guestSessionId, patientRecordId, "admin".equals(role) || "staff".equals(role));
        
        return ResponseEntity.ok(Map.of(
                "success", true,
                "appointment", appointmentData,
                "message", "Booking Successfully Done! \uD83C\uDF89"
        ));
    }

    @GetMapping
    public ResponseEntity<Map<String, Object>> getAppointments(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !("admin".equals(user.get("role")) || "staff".equals(user.get("role")))) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Staff access required"));
        }

        return ResponseEntity.ok(Map.of("appointments", appointmentService.getAllAppointments()));
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Map<String, Object>> deleteAppointment(@PathVariable Long id, HttpSession session) {
        if (!isStaff(session)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", "Staff access required"));
        appointmentService.deleteAppointment(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @DeleteMapping
    public ResponseEntity<Map<String, Object>> clearAppointments(HttpSession session) {
        if (!isStaff(session)) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", "Staff access required"));
        appointmentService.clearAppointments();
        return ResponseEntity.ok(Map.of("success", true));
    }

    private boolean isStaff(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        return user != null && ("admin".equals(user.get("role")) || "staff".equals(user.get("role")));
    }

    @GetMapping("/my")
    public ResponseEntity<Map<String, Object>> myAppointments(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }
        if (!"guest".equals(user.get("role"))) {
            return ResponseEntity.ok(Map.of("success", false, "message", "Only available for guests"));
        }
        Long patientId = user.get("patientId") == null
                ? appointmentService.findPatientIdByPhone(String.valueOf(user.get("phone")))
                : Long.valueOf(user.get("patientId").toString());
        if (patientId == null) return ResponseEntity.ok(Map.of("appointments", java.util.List.of()));
        user.put("patientId", patientId);
        return ResponseEntity.ok(Map.of("appointments", appointmentService.getGuestAppointments(patientId)));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<Map<String, Object>> completeAppointment(@PathVariable Long id, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !("admin".equals(user.get("role")) || "staff".equals(user.get("role")))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        appointmentService.completeAppointment(id);
        return ResponseEntity.ok(Map.of("success", true));
    }

    @PutMapping("/{id}/cancel")
    public ResponseEntity<Map<String, Object>> cancelAppointment(@PathVariable Long id, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !("admin".equals(user.get("role")) || "staff".equals(user.get("role")))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        appointmentService.cancelAppointment(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}