package com.hms.service;

import com.hms.dto.AppointmentRequest;
import com.hms.config.ForbiddenOperationException;
import com.hms.model.Appointment;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.repository.AppointmentRepository;
import com.hms.repository.DoctorRepository;
import com.hms.repository.PatientRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientRepository patientRepository;

    public AppointmentService(AppointmentRepository appointmentRepository, DoctorRepository doctorRepository, PatientRepository patientRepository) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientRepository = patientRepository;
    }

    private Map<String, Object> buildAppointmentMap(Appointment a, Map<Long, Doctor> doctorMap, Map<Long, Patient> patientMap) {
        Map<String, Object> map = new LinkedHashMap<>();
        map.put("id", a.getId());
        map.put("patient_id", a.getPatientId());
        map.put("doctor_id", a.getDoctorId());
        map.put("appointment_date", a.getAppointmentDate());
        map.put("appointment_time", a.getAppointmentTime());
        map.put("status", a.getStatus());
        map.put("guest_session_id", a.getGuestSessionId());
        map.put("created_at", a.getCreatedAt());
        
        Doctor d = doctorMap.get(a.getDoctorId());
        if (d != null) {
            map.put("doctor_name", d.getName());
            map.put("specialization", d.getSpecialization());
        }
        
        Patient p = patientMap.get(a.getPatientId());
        if (p != null) {
            map.put("patient_name", p.getName());
        }
        return map;
    }

    @Transactional
    public Map<String, Object> createAppointment(AppointmentRequest request, String guestSessionId, Long patientRecordId, boolean staff) {
        if (LocalDateTime.of(request.getAppointmentDate(), request.getAppointmentTime()).isBefore(LocalDateTime.now())) {
            throw new IllegalArgumentException("Appointment date and time must be in the future");
        }
        Patient patient = patientRepository.findById(request.getPatientId())
                .orElseThrow(() -> new EntityNotFoundException("Patient not found"));
        if (!staff && (patientRecordId == null || !patientRecordId.equals(patient.getId()))) {
            throw new ForbiddenOperationException("You can only book appointments for your own patient record");
        }
        Doctor doctor = doctorRepository.findById(request.getDoctorId())
                .orElseThrow(() -> new EntityNotFoundException("Doctor not found"));
        if (!"Available".equalsIgnoreCase(doctor.getStatus())) {
            throw new IllegalArgumentException("This doctor is not currently available");
        }
        if (appointmentRepository.existsByDoctorIdAndAppointmentDateAndAppointmentTimeAndStatus(
                request.getDoctorId(), request.getAppointmentDate(), request.getAppointmentTime(), "Scheduled")) {
            throw new IllegalArgumentException("This appointment slot has already been booked");
        }
        if (appointmentRepository.existsByPatientIdAndAppointmentDateAndAppointmentTimeAndStatus(
                request.getPatientId(), request.getAppointmentDate(), request.getAppointmentTime(), "Scheduled")) {
            throw new IllegalArgumentException("This patient already has an appointment at that time");
        }
        Appointment appointment = new Appointment();
        appointment.setPatientId(request.getPatientId());
        appointment.setDoctorId(request.getDoctorId());
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setGuestSessionId(guestSessionId);
        appointment.setStatus("Scheduled");
        Appointment saved = appointmentRepository.save(appointment);
        
        Map<Long, Doctor> dMap = Map.of(doctor.getId(), doctor);
        Map<Long, Patient> pMap = Map.of(patient.getId(), patient);
        
        return buildAppointmentMap(saved, dMap, pMap);
    }

    public List<Map<String, Object>> getAllAppointments() {
        List<Appointment> appointments = appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
        return resolveAndBuild(appointments);
    }

    public List<Map<String, Object>> getTodayAppointments() {
        return resolveAndBuild(appointmentRepository.findByAppointmentDateOrderByAppointmentTimeAsc(LocalDate.now()));
    }

    @Transactional
    public void deleteAppointment(Long id) {
        if (!appointmentRepository.existsById(id)) throw new EntityNotFoundException("Appointment not found");
        appointmentRepository.deleteById(id);
    }

    @Transactional
    public void clearAppointments() {
        appointmentRepository.deleteAllInBatch();
    }

    public List<Map<String, Object>> getGuestAppointments(Long patientId) {
        List<Appointment> appointments = appointmentRepository.findByPatientIdOrderByAppointmentDateAscAppointmentTimeAsc(patientId);
        return resolveAndBuild(appointments);
    }

    public Long findPatientIdByPhone(String phone) {
        return patientRepository.findByPhone(phone).map(Patient::getId).orElse(null);
    }

    private List<Map<String, Object>> resolveAndBuild(List<Appointment> appointments) {
        List<Long> doctorIds = appointments.stream().map(Appointment::getDoctorId).filter(id -> id != null).distinct().collect(Collectors.toList());
        List<Long> patientIds = appointments.stream().map(Appointment::getPatientId).filter(id -> id != null).distinct().collect(Collectors.toList());
        
        Map<Long, Doctor> doctorMap = doctorRepository.findAllById(doctorIds).stream().collect(Collectors.toMap(Doctor::getId, d -> d));
        Map<Long, Patient> patientMap = patientRepository.findAllById(patientIds).stream().collect(Collectors.toMap(Patient::getId, p -> p));
        
        return appointments.stream()
                .map(a -> buildAppointmentMap(a, doctorMap, patientMap))
                .collect(Collectors.toList());
    }

    public void completeAppointment(Long id) {
        Appointment a = appointmentRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Appointment not found"));
        a.setStatus("Completed");
        appointmentRepository.save(a);
    }

    public void cancelAppointment(Long id) {
        Appointment a = appointmentRepository.findById(id).orElseThrow(() -> new EntityNotFoundException("Appointment not found"));
        a.setStatus("Cancelled");
        appointmentRepository.save(a);
    }
}