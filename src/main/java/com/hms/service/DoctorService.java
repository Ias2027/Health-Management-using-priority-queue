package com.hms.service;

import com.hms.dto.DoctorRequest;
import com.hms.model.Doctor;
import com.hms.repository.DoctorRepository;
import jakarta.persistence.EntityNotFoundException;
import org.springframework.stereotype.Service;

import java.util.List;

@Service
public class DoctorService {

    private final DoctorRepository doctorRepository;

    public DoctorService(DoctorRepository doctorRepository) {
        this.doctorRepository = doctorRepository;
    }

    public List<Doctor> getAllDoctors() {
        return doctorRepository.findAllByOrderByNameAsc();
    }

    public Doctor createDoctor(DoctorRequest request) {
        Doctor doctor = new Doctor();
        doctor.setName(request.getName());
        doctor.setSpecialization(request.getSpecialization());
        doctor.setExperienceYears(request.getExperienceYears());
        doctor.setStatus(validatedStatus(request.getStatus()));
        return doctorRepository.save(doctor);
    }

    public void updateDoctor(Long id, DoctorRequest request) {
        Doctor doctor = doctorRepository.findById(id)
                .orElseThrow(() -> new EntityNotFoundException("Doctor not found"));
        doctor.setName(request.getName());
        doctor.setSpecialization(request.getSpecialization());
        doctor.setExperienceYears(request.getExperienceYears());
        if (request.getStatus() != null) {
            doctor.setStatus(validatedStatus(request.getStatus()));
        }
        doctorRepository.save(doctor);
    }

    public void deleteDoctor(Long id) {
        if (!doctorRepository.existsById(id)) {
            throw new EntityNotFoundException("Doctor not found");
        }
        doctorRepository.deleteById(id);
    }

    private String validatedStatus(String status) {
        if (status == null || status.isBlank()) return "Available";
        if ("Available".equalsIgnoreCase(status)) return "Available";
        if ("Unavailable".equalsIgnoreCase(status)) return "Unavailable";
        throw new IllegalArgumentException("Doctor status must be Available or Unavailable");
    }
}
