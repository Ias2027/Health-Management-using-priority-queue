package com.hms.service;

import com.hms.dto.AppointmentRequest;
import com.hms.model.Appointment;
import com.hms.model.Doctor;
import com.hms.model.Patient;
import com.hms.repository.AppointmentRepository;
import com.hms.repository.DoctorRepository;
import com.hms.repository.PatientRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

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

    public Map<String, Object> createAppointment(AppointmentRequest request, String guestSessionId) {
        Appointment appointment = new Appointment();
        appointment.setPatientId(request.getPatientId());
        appointment.setDoctorId(request.getDoctorId());
        appointment.setAppointmentDate(request.getAppointmentDate());
        appointment.setAppointmentTime(request.getAppointmentTime());
        appointment.setGuestSessionId(guestSessionId);
        appointment.setStatus("Scheduled");
        Appointment saved = appointmentRepository.save(appointment);
        
        Map<Long, Doctor> dMap = doctorRepository.findById(saved.getDoctorId()).stream().collect(Collectors.toMap(Doctor::getId, d -> d));
        Map<Long, Patient> pMap = request.getPatientId() != null ? patientRepository.findById(request.getPatientId()).stream().collect(Collectors.toMap(Patient::getId, p -> p)) : Map.of();
        
        return buildAppointmentMap(saved, dMap, pMap);
    }

    public List<Map<String, Object>> getAllAppointments() {
        List<Appointment> appointments = appointmentRepository.findAllByOrderByAppointmentDateAscAppointmentTimeAsc();
        return resolveAndBuild(appointments);
    }

    public List<Map<String, Object>> getGuestAppointments(String guestSessionId) {
        List<Appointment> appointments = appointmentRepository.findByGuestSessionIdOrderByAppointmentDateAscAppointmentTimeAsc(guestSessionId);
        return resolveAndBuild(appointments);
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
