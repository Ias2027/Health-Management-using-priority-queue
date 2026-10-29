package com.hms.config;

import com.hms.model.Doctor;
import com.hms.model.User;
import com.hms.repository.DoctorRepository;
import com.hms.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import java.util.UUID;

@Component
public class DataInitializer implements CommandLineRunner {
    private static final Logger log = LoggerFactory.getLogger(DataInitializer.class);

    private final DoctorRepository doctorRepository;
    private final UserRepository userRepository;

    public DataInitializer(DoctorRepository doctorRepository, UserRepository userRepository) {
        this.doctorRepository = doctorRepository;
        this.userRepository = userRepository;
    }

    @Override
    public void run(String... args) {
        provisionConfiguredAdmin();
        if (doctorRepository.count() == 0) {
            Doctor d1 = new Doctor();
            d1.setName("Dr. Rajesh Sharma");
            d1.setSpecialization("General Medicine");
            d1.setExperienceYears(15);
            doctorRepository.save(d1);

            Doctor d2 = new Doctor();
            d2.setName("Dr. Priya Patel");
            d2.setSpecialization("Cardiology");
            d2.setExperienceYears(12);
            doctorRepository.save(d2);

            Doctor d3 = new Doctor();
            d3.setName("Dr. Amit Singh");
            d3.setSpecialization("Orthopedics");
            d3.setExperienceYears(10);
            doctorRepository.save(d3);

            Doctor d4 = new Doctor();
            d4.setName("Dr. Neha Gupta");
            d4.setSpecialization("Neurology");
            d4.setExperienceYears(8);
            doctorRepository.save(d4);

            Doctor d5 = new Doctor();
            d5.setName("Dr. Vikram Kumar");
            d5.setSpecialization("Pediatrics");
            d5.setExperienceYears(14);
            doctorRepository.save(d5);

            log.info("Default doctor directory initialized");
        }
    }

    private void provisionConfiguredAdmin() {
        String username = System.getenv("HMS_ADMIN_USERNAME");
        String password = System.getenv("HMS_ADMIN_PASSWORD");
        User legacyDefault = userRepository.findByUsername("admin").orElse(null);
        boolean usesPublicDefault = legacyDefault != null && BCrypt.checkpw("admin123", legacyDefault.getPassword());
        if ((username == null || username.isBlank()) && (password == null || password.isBlank())) {
            if (usesPublicDefault) throw new IllegalStateException("The legacy default admin account is enabled. Configure HMS_ADMIN_USERNAME and HMS_ADMIN_PASSWORD to rotate it before startup.");
            return;
        }
        if (username == null || username.isBlank() || password == null || password.length() < 12) {
            throw new IllegalStateException("Configure both HMS_ADMIN_USERNAME and an HMS_ADMIN_PASSWORD of at least 12 characters");
        }
        if (usesPublicDefault) {
            String replacement = "admin".equals(username)
                    ? password
                    : "disabled-" + UUID.randomUUID() + UUID.randomUUID();
            legacyDefault.setPassword(BCrypt.hashpw(replacement, BCrypt.gensalt(12)));
            userRepository.save(legacyDefault);
        }
        User configuredAdmin = userRepository.findByUsername(username).orElseGet(User::new);
        configuredAdmin.setUsername(username);
        configuredAdmin.setPassword(BCrypt.hashpw(password, BCrypt.gensalt(12)));
        if (configuredAdmin.getFullName() == null || configuredAdmin.getFullName().isBlank()) {
            configuredAdmin.setFullName("CareFlow Administrator");
        }
        configuredAdmin.setRole("admin");
        userRepository.save(configuredAdmin);
    }
}