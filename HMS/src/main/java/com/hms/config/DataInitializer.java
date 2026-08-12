package com.hms.config;

import com.hms.model.Doctor;
import com.hms.model.User;
import com.hms.repository.DoctorRepository;
import com.hms.repository.UserRepository;
import org.mindrot.jbcrypt.BCrypt;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

@Component
public class DataInitializer implements CommandLineRunner {

    private final UserRepository userRepository;
    private final DoctorRepository doctorRepository;

    public DataInitializer(UserRepository userRepository, DoctorRepository doctorRepository) {
        this.userRepository = userRepository;
        this.doctorRepository = doctorRepository;
    }

    @Override
    public void run(String... args) throws Exception {
        if (userRepository.findByUsername("admin").isEmpty()) {
            User admin = new User();
            admin.setUsername("admin");
            admin.setPassword(BCrypt.hashpw("admin123", BCrypt.gensalt(10)));
            admin.setFullName("Administrator");
            admin.setRole("admin");
            userRepository.save(admin);
            System.out.println("Default admin user created (username: admin, password: admin123)");
        }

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

            System.out.println("Default doctors seeded");
        }
    }
}
