package com.hms.repository;

import com.hms.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;
import java.time.LocalDate;
import java.time.LocalTime;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
    List<Appointment> findByGuestSessionIdOrderByAppointmentDateAscAppointmentTimeAsc(String guestSessionId);
    boolean existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(Long doctorId, LocalDate date, LocalTime time, String status);
    boolean existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatus(Long patientId, LocalDate date, LocalTime time, String status);
    List<Appointment> findByPatientIdOrderByAppointmentDateAscAppointmentTimeAsc(Long patientId);
    List<Appointment> findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate date);
}