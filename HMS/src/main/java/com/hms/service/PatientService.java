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

    public Map<String, Object> createPatient(PatientRequest request, String guestSessionId) {
        Patient patient = new Patient();
        patient.setName(request.getName());
        patient.setAge(request.getAge());
        patient.setGender(request.getGender());
        patient.setPhone(request.getPhone());
        patient.setConditionDesc(request.getConditionDescription());
        patient.setSeverity(request.getSeverity());
        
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

    public Map<String, Object> getQueuePosition(String guestSessionId) {
        List<Patient> patients = patientRepository.findByGuestSessionIdAndStatusOrderByAdmittedAtDesc(guestSessionId, "Waiting");
        if (patients == null || patients.isEmpty()) {
            throw new EntityNotFoundException("No waiting patient found");
        }

        Patient patient = patients.get(0);
        long position = patientRepository.countPatientsAheadInQueue(patient.getPriorityScore(), patient.getAdmittedAt()) + 1;
        long totalWaiting = patientRepository.countByStatus("Waiting");

        return Map.of(
                "patient", patient,
                "position", position,
                "totalWaiting", totalWaiting
        );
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
}
