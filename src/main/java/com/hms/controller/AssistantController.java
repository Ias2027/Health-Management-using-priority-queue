package com.hms.controller;

import com.hms.dto.AssistantRequest;
import com.hms.service.CareAssistantService;
import com.hms.service.AssistantIntentService;
import com.hms.service.AppointmentService;
import jakarta.servlet.http.HttpSession;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import com.hms.model.AssistantFaq;
import com.hms.repository.AssistantFaqRepository;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.core.env.Environment;
import java.time.LocalDateTime;
import java.util.List;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.Objects;
import jakarta.validation.constraints.NotNull;

import java.util.Map;

@RestController
@RequestMapping("/api/assistant")
public class AssistantController {
    private final CareAssistantService assistantService;
    private final AssistantIntentService intentService;
    private final AppointmentService appointmentService;
    private final AssistantFaqRepository faqRepository;
    private final Environment environment;
    private final boolean demoApprovalEnabled;
    public AssistantController(CareAssistantService assistantService, AssistantIntentService intentService, AppointmentService appointmentService,
                               AssistantFaqRepository faqRepository, Environment environment,
                               @Value("${careflow.ai.demo-approval-enabled:false}") boolean demoApprovalEnabled) {
        this.assistantService = assistantService;
        this.intentService = intentService;
        this.appointmentService = appointmentService;
        this.faqRepository = faqRepository;
        this.environment = environment;
        this.demoApprovalEnabled = demoApprovalEnabled;
    }

    @GetMapping("/admin/faqs")
    public ResponseEntity<Map<String, Object>> listFaqs(@RequestParam(defaultValue = "all") String status, HttpSession session) {
        if (!isAdmin(session)) return forbidden();
        List<AssistantFaq> rows = switch (status) {
            case "all" -> faqRepository.findAllByOrderByCategoryAscTitleAsc();
            case "pending" -> faqRepository.findByApprovedFalseOrderByCategoryAscTitleAsc();
            case "approved" -> faqRepository.findByApprovedTrue();
            default -> null;
        };
        if (rows == null) return ResponseEntity.badRequest().body(Map.of("success", false, "message", "Status must be all, pending, or approved"));
        return ResponseEntity.ok(Map.of("success", true, "demoApprovalEnabled", demoAllowed(), "faqs", rows.stream().map(this::faqView).toList()));
    }

    @PutMapping("/admin/faqs/{id}/approval")
    public ResponseEntity<Map<String, Object>> setFaqApproval(@PathVariable String id, @Valid @RequestBody ApprovalRequest body, HttpSession session) {
        if (!isAdmin(session)) return forbidden();
        AssistantFaq faq = faqRepository.findById(id).orElse(null);
        if (faq == null) return ResponseEntity.status(HttpStatus.NOT_FOUND).body(Map.of("success", false, "message", "FAQ not found"));
        faq.setApproved(Boolean.TRUE.equals(body.approved()));
        faq.setApprovedBy(faq.isApproved() ? adminName(session) : null);
        faq.setApprovedAt(faq.isApproved() ? LocalDateTime.now() : null);
        faqRepository.save(faq);
        return ResponseEntity.ok(Map.of("success", true, "faq", faqView(faq)));
    }

    @PostMapping("/admin/faqs/approve-all-demo")
    public ResponseEntity<Map<String, Object>> approveAllDemoFaqs(HttpSession session) {
        if (!isAdmin(session)) return forbidden();
        if (!demoAllowed()) return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", "Bulk approval is available only in the local demo profile"));
        List<AssistantFaq> pending = faqRepository.findByApprovedFalseAndDemoContentTrueOrderByCategoryAscTitleAsc();
        LocalDateTime now = LocalDateTime.now();
        pending.forEach(faq -> { faq.setApproved(true); faq.setApprovedBy(adminName(session)); faq.setApprovedAt(now); faq.setDemoContent(true); });
        faqRepository.saveAll(pending);
        return ResponseEntity.ok(Map.of("success", true, "approvedCount", pending.size(), "message", "Demo FAQ entries approved for local demonstration"));
    }

    @GetMapping("/admin/today")
    public ResponseEntity<Map<String, Object>> todayAppointments(HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null || !("admin".equals(user.get("role")) || "staff".equals(user.get("role")))) {
            return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", "Staff access required"));
        }
        return ResponseEntity.ok(Map.of("success", true, "appointments", appointmentService.getTodayAppointments()));
    }

    @PostMapping("/ask")
    public ResponseEntity<Map<String, Object>> ask(@Valid @RequestBody AssistantRequest request, HttpSession session) {
        @SuppressWarnings("unchecked")
        Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        if (user == null) return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body(Map.of("success", false, "message", "Login required"));
        if (!allowAssistantRequest(session)) return ResponseEntity.status(HttpStatus.TOO_MANY_REQUESTS)
                .body(Map.of("success", false, "message", "Too many assistant requests. Wait a moment and try again."));
        try {
            CareAssistantService.Answer answer = assistantService.answer(request.getQuestion());
            AssistantIntentService.IntentResult intent = intentService.detect(request.getQuestion());
            return ResponseEntity.ok(Map.of("success", true, "answer", answer.answer(), "sources", answer.sources(),
                    "grounded", answer.grounded(), "intent", intent.intent(), "preferences", intent.preferences(),
                    "missingFields", intent.missingFields(), "doctorOptions", intent.doctorOptions()));
        } catch (CareAssistantService.AssistantUnavailableException ex) {
            return ResponseEntity.status(HttpStatus.SERVICE_UNAVAILABLE).body(Map.of("success", false, "message", ex.getMessage()));
        }
    }

    @SuppressWarnings("unchecked")
    private boolean allowAssistantRequest(HttpSession session) {
        long now = System.currentTimeMillis();
        Deque<Long> requests = (Deque<Long>) session.getAttribute("assistantRequestTimes");
        if (requests == null) { requests = new ArrayDeque<>(); session.setAttribute("assistantRequestTimes", requests); }
        synchronized (session) {
            while (!requests.isEmpty() && now - requests.peekFirst() >= 60_000) requests.removeFirst();
            if (requests.size() >= 20 || (!requests.isEmpty() && now - requests.peekLast() < 750)) return false;
            requests.addLast(now);
            return true;
        }
    }

    private boolean isAdmin(HttpSession session) {
        @SuppressWarnings("unchecked") Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        return user != null && "admin".equals(user.get("role"));
    }
    private boolean demoAllowed() {
        return demoApprovalEnabled && List.of(environment.getActiveProfiles()).contains("local");
    }
    private String adminName(HttpSession session) {
        @SuppressWarnings("unchecked") Map<String, Object> user = (Map<String, Object>) session.getAttribute("user");
        return Objects.toString(user.get("username"), "admin");
    }
    private Map<String, Object> faqView(AssistantFaq faq) {
        try {
            Map<String, Object> view = new java.util.LinkedHashMap<>();
            view.put("id", faq.getId()); view.put("title", faq.getTitle()); view.put("question", faq.getQuestion());
            view.put("answer", faq.getAnswer()); view.put("category", faq.getCategory());
            view.put("keywords", new com.fasterxml.jackson.databind.ObjectMapper().readTree(faq.getKeywordsJson()));
            view.put("source", faq.getSource()); view.put("language", faq.getLanguage());
            view.put("approved", faq.isApproved()); view.put("demoContent", faq.isDemoContent());
            view.put("approvedBy", Objects.toString(faq.getApprovedBy(), "")); view.put("approvedAt", Objects.toString(faq.getApprovedAt(), ""));
            return view;
        } catch (Exception ex) { return Map.of("id", faq.getId(), "title", faq.getTitle(), "approved", faq.isApproved()); }
    }
    private ResponseEntity<Map<String, Object>> forbidden() {
        return ResponseEntity.status(HttpStatus.FORBIDDEN).body(Map.of("success", false, "message", "Admin access required"));
    }
    public record ApprovalRequest(@NotNull Boolean approved) {}
}