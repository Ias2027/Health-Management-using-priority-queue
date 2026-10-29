package com.hms.service;

import com.hms.dto.AppointmentRequest;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.repository.AppointmentRepository;
import com.hms.repository.DoctorRepository;
import com.hms.repository.PatientRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.LocalTime;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class AppointmentServiceTest {
    @Mock AppointmentRepository appointmentRepository;
    @Mock DoctorRepository doctorRepository;
    @Mock PatientRepository patientRepository;
    @InjectMocks AppointmentService service;

    private AppointmentRequest request;
    private Patient patient;
    private Doctor doctor;

    @BeforeEach
    void setUp() {
        request = new AppointmentRequest();
        request.setPatientId(7L);
        request.setDoctorId(12L);
        request.setAppointmentDate(LocalDate.now().plusDays(1));
        request.setAppointmentTime(LocalTime.of(10, 30));
        patient = new Patient();
        patient.setId(7L);
        patient.setPhone("9876543210");
        doctor = new Doctor();
        doctor.setId(12L);
        doctor.setStatus("Available");
    }

    @Test
    void rejectsPastAppointment() {
        request.setAppointmentDate(LocalDate.now().minusDays(1));
        assertThrows(IllegalArgumentException.class, () -> service.createAppointment(request, "g", patient.getId(), false));
        verifyNoInteractions(patientRepository, doctorRepository, appointmentRepository);
    }

    @Test
    void rejectsBookingForAnotherPatientsRecord() {
        when(patientRepository.findById(7L)).thenReturn(Optional.of(patient));
        assertThrows(RuntimeException.class, () -> service.createAppointment(request, "g", 99L, false));
        verifyNoInteractions(doctorRepository, appointmentRepository);
    }

    @Test
    void rejectsOccupiedSlot() {
        when(patientRepository.findById(7L)).thenReturn(Optional.of(patient));
        when(doctorRepository.findById(12L)).thenReturn(Optional.of(doctor));
        when(appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
                12L, request.getAppointmentDate(), request.getAppointmentTime(), "Scheduled")).thenReturn(true);

        assertThrows(IllegalArgumentException.class,
                () -> service.createAppointment(request, "g", patient.getId(), false));
        verify(appointmentRepository, never()).save(any());
    }
}
