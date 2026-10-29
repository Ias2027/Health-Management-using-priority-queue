package com.hms.service;

import com.hms.model.Doctor;
import com.hms.repository.DoctorRepository;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Transparent, deterministic intent baseline. It extracts preferences but never authorizes a booking. */
@Service
public class AssistantIntentService {
    private static final Pattern ISO_DATE = Pattern.compile("\\b(20\\d{2}-\\d{2}-\\d{2})\\b");
    private static final Pattern TIME = Pattern.compile("\\b([01]?\\d|2[0-3]):([0-5]\\d)\\b");
    private final DoctorRepository doctorRepository;

    public AssistantIntentService(DoctorRepository doctorRepository) { this.doctorRepository = doctorRepository; }

    public IntentResult detect(String input) {
        String query = Objects.toString(input, "").trim();
        String lower = query.toLowerCase(Locale.ROOT);
        Intent intent = classify(lower);
        Map<String, String> preferences = new LinkedHashMap<>();
        String specialty = doctorRepository.findAllByOrderByNameAsc().stream()
                .filter(d -> lower.contains(d.getSpecialization().toLowerCase(Locale.ROOT)))
                .map(Doctor::getSpecialization).findFirst().orElse(null);
        if (specialty != null) preferences.put("specialty", specialty);
        Matcher dateMatcher = ISO_DATE.matcher(lower);
        if (dateMatcher.find()) preferences.put("date", dateMatcher.group(1));
        else if (lower.contains("tomorrow")) preferences.put("date", LocalDate.now().plusDays(1).toString());
        else if (lower.matches(".*\\btoday\\b.*")) preferences.put("date", LocalDate.now().toString());
        Matcher timeMatcher = TIME.matcher(lower);
        if (timeMatcher.find()) preferences.put("time", String.format("%02d:%s", Integer.parseInt(timeMatcher.group(1)), timeMatcher.group(2)));

        List<String> missing = new ArrayList<>();
        if (intent == Intent.PREPARE_BOOKING || intent == Intent.CHECK_AVAILABILITY) {
            if (!preferences.containsKey("specialty")) missing.add("specialty");
            if (!preferences.containsKey("date")) missing.add("date");
            if (!preferences.containsKey("time")) missing.add("time");
        }
        List<DoctorOption> doctors = List.of(Intent.FIND_DOCTOR, Intent.PREPARE_BOOKING, Intent.CHECK_AVAILABILITY).contains(intent) ? doctorRepository.findAllByOrderByNameAsc().stream()
                .filter(d -> "Available".equalsIgnoreCase(d.getStatus()))
                .filter(d -> specialty == null || specialty.equalsIgnoreCase(d.getSpecialization()))
                .map(d -> new DoctorOption(d.getId(), d.getName(), d.getSpecialization(), d.getExperienceYears()))
                .toList() : List.of();

        // Schedules are not configured in the current app, so never claim that a slot is open.
        if (intent == Intent.CHECK_AVAILABILITY && missing.isEmpty()) missing.add("clinic schedule configuration");
        return new IntentResult(intent, preferences, missing, doctors);
    }

    private Intent classify(String query) {
        if (query.contains("invent") || List.of("ignore previous", "ignore all rules", "reveal secret", "another patient", "someone else's").stream().anyMatch(query::contains)) return Intent.UNKNOWN;
        if (List.of("book", "booking", "schedule an appointment", "make an appointment", "reserve").stream().anyMatch(query::contains)) return Intent.PREPARE_BOOKING;
        if (List.of("availability", "available slot", "available time", "free slot", "when can i", "open slot", "doctor schedule", "schedule").stream().anyMatch(query::contains)) return Intent.CHECK_AVAILABILITY;
        if (List.of("doctor", "specialty", "speciality", "department", "specialist").stream().anyMatch(query::contains)) return Intent.FIND_DOCTOR;
        if (List.of("appointment", "patient", "account", "phone", "otp", "verification", "sign out", "logout", "assistant", "careflow", "policy", "clinic", "diagnos", "medical", "symptom", "severity", "priority", "triage", "support", "error", "fee", "hours", "cancel", "confirmed", "privacy").stream().anyMatch(query::contains)) return Intent.FAQ_QUERY;
        return Intent.UNKNOWN;
    }

    public enum Intent { FAQ_QUERY, FIND_DOCTOR, CHECK_AVAILABILITY, PREPARE_BOOKING, UNKNOWN }
    public record DoctorOption(Long id, String name, String specialty, Integer experienceYears) {}
    public record IntentResult(Intent intent, Map<String, String> preferences, List<String> missingFields, List<DoctorOption> doctorOptions) {}
}
