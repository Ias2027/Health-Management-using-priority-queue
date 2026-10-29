package com.hms.service;

import com.hms.dto.PatientRequest;
import com.hms.model.Patient;
import com.hms.repository.PatientRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.util.List;
import java.util.Map;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    public int calculatePriorityScore(String severity, int age) {
        int score = 0;
        if (severity != null) {
            switch (severity) {
                case "Critical": score += 40; break;
                case "High": score += 30; break;
                case "Medium": score += 20; break;
                case "Low": score += 10; break;
            }
        }
        if (age >= 60) score += 15;
        else if (age <= 5) score += 10;
        return score;
    }

    public Map<String, Object> createPatient(PatientRequest request, String guestSessionId, boolean staff) {
        String phone = request.getPhone().trim();
        if (patientRepository.existsByPhone(phone)) {
            throw new IllegalArgumentException("A patient account already exists for this verified phone number");
        }
        Patient patient = new Patient();
        patient.setName(request.getName());
        patient.setAge(request.getAge());
        patient.setGender(request.getGender());
        patient.setPhone(phone);
        patient.setConditionDesc(request.getConditionDescription());
        patient.setSeverity(staff ? request.getSeverity() : "Pending Review");
        
        patient.setPriorityScore(calculatePriorityScore(patient.getSeverity(), patient.getAge()));
        patient.setStatus("Waiting");
        patient.setAdmittedAt(LocalDateTime.now());

        if (guestSessionId != null) {
            patient.setGuestSessionId(guestSessionId);
        }

        Patient savedPatient = patientRepository.save(patient);
        long position = patientRepository.countPatientsAheadInQueue(savedPatient.getPriorityScore(), savedPatient.getAdmittedAt()) + 1;

        return Map.of("patient", savedPatient, "queuePosition", position);
    }

    public List<Patient> getAllPatientsSorted() {
        return patientRepository.findAllSortedByPriority();
    }

    public List<Patient> searchPatients(String query) {
        return patientRepository.searchPatients("%" + query + "%");
    }

    public Map<String, Object> getQueuePosition(Long patientId) {
        Patient patient = patientRepository.findById(patientId)
                .filter(p -> "Waiting".equals(p.getStatus()))
                .orElseThrow(() -> new EntityNotFoundException("No waiting patient found"));
        long position = patientRepository.countPatientsAheadInQueue(patient.getPriorityScore(), patient.getAdmittedAt()) + 1;
        long totalWaiting = patientRepository.countByStatus("Waiting");

        return Map.of(
                "patient", patient,
                "position", position,
                "totalWaiting", totalWaiting
        );
    }

    public Long findPatientIdByPhone(String phone) {
        return patientRepository.findByPhone(phone).map(Patient::getId).orElse(null);
    }

    public Patient findPatientByPhone(String phone) {
        return patientRepository.findByPhone(phone).orElse(null);
    }

    public void dischargePatient(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found"));
        patient.setStatus("Discharged");
        patient.setDischargedAt(LocalDateTime.now());
        patientRepository.save(patient);
    }

    public void treatPatient(Long id) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found"));
        patient.setStatus("In Treatment");
        patientRepository.save(patient);
    }

    public void assignClinicalPriority(Long id, String severity) {
        Patient patient = patientRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Patient not found"));
        if (!List.of("Critical", "High", "Medium", "Low").contains(severity)) {
            throw new IllegalArgumentException("Severity must be Critical, High, Medium, or Low");
        }
        patient.setSeverity(severity);
        patient.setPriorityScore(calculatePriorityScore(severity, patient.getAge()));
        patientRepository.save(patient);
    }
}
