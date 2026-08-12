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

        String guestSessionId = ("guest".equals(user.get("role")) && user.get("guestId") != null) ? user.get("guestId").toString() : null;
        
        Map<String, Object> appointmentData = appointmentService.createAppointment(request, guestSessionId);
        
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
        if (user == null) {
            return ResponseEntity.status(HttpStatus.UNAUTHORIZED)
                    .body(Map.of("success", false, "message", "Login required"));
        }

        return ResponseEntity.ok(Map.of("appointments", appointmentService.getAllAppointments()));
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

        String guestId = (String) user.get("guestId");
        return ResponseEntity.ok(Map.of("appointments", appointmentService.getGuestAppointments(guestId)));
    }

    @PutMapping("/{id}/complete")
    public ResponseEntity<Map<String, Object>> completeAppointment(@PathVariable Long id, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !"admin".equals(user.get("role"))) {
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
        if (user == null || !"admin".equals(user.get("role"))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN)
                    .body(Map.of("success", false, "message", "Admin access required"));
        }

        appointmentService.cancelAppointment(id);
        return ResponseEntity.ok(Map.of("success", true));
    }
}
