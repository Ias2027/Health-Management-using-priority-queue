package com.hms.repository;

import com.hms.model.Appointment;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {
    List<Appointment> findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
    List<Appointment> findByGuestSessionIdOrderByAppointmentDateAscAppointmentTimeAsc(String guestSessionId);
}
