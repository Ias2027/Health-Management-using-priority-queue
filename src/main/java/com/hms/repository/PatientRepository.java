package com.hms.repository;

import com.hms.model.Patient;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.LocalDateTime;
import java.util.List;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    boolean existsByPhone(String phone);
    java.util.Optional<Patient> findByPhone(String phone);
    
    List<Patient> findTop5ByOrderByAdmittedAtDesc();
    
    long countByStatus(String status);
    
    List<Patient> findByGuestSessionIdAndStatusOrderByAdmittedAtDesc(String guestSessionId, String status);

    @Query("SELECT COUNT(p) FROM Patient p WHERE p.status = 'Waiting' AND (p.priorityScore > :score OR (p.priorityScore = :score AND p.admittedAt < :admittedAt))")
    long countPatientsAheadInQueue(@Param("score") int score, @Param("admittedAt") LocalDateTime admittedAt);

    @Query("SELECT p FROM Patient p WHERE LOWER(p.name) LIKE LOWER(:term) OR LOWER(p.phone) LIKE LOWER(:term) OR LOWER(p.conditionDesc) LIKE LOWER(:term)")
    List<Patient> searchPatients(@Param("term") String term);

    @Query("SELECT p FROM Patient p ORDER BY CASE p.status WHEN 'Waiting' THEN 1 WHEN 'In Treatment' THEN 2 WHEN 'Discharged' THEN 3 END, p.priorityScore DESC, p.admittedAt ASC")
    List<Patient> findAllSortedByPriority();
}