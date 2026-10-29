package com.hms.service;

import com.hms.model.Doctor;
import com.hms.repository.DoctorRepository;
import org.junit.jupiter.api.Test;
import java.util.List;
import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;

class AssistantIntentServiceTest {
    @Test
    void extractsBookingPreferencesAndMissingFieldsWithoutAuthorizingAction() {
        DoctorRepository doctors = mock(DoctorRepository.class);
        Doctor doctor = new Doctor(); doctor.setName("Dr. Patel"); doctor.setSpecialization("Cardiology"); doctor.setStatus("Available");
        when(doctors.findAllByOrderByNameAsc()).thenReturn(List.of(doctor));
        AssistantIntentService.IntentResult result = new AssistantIntentService(doctors).detect("Book Cardiology on 2026-11-08 at 10:30");
        assertEquals(AssistantIntentService.Intent.PREPARE_BOOKING, result.intent());
        assertEquals("Cardiology", result.preferences().get("specialty"));
        assertEquals("2026-11-08", result.preferences().get("date"));
        assertEquals("10:30", result.preferences().get("time"));
        assertTrue(result.missingFields().isEmpty());
    }

    @Test
    void availabilityIntentNeverClaimsSlotsWithoutConfiguredSchedules() {
        DoctorRepository doctors = mock(DoctorRepository.class);
        Doctor doctor = new Doctor(); doctor.setSpecialization("Cardiology");
        when(doctors.findAllByOrderByNameAsc()).thenReturn(List.of(doctor));
        AssistantIntentService.IntentResult result = new AssistantIntentService(doctors).detect("Check Cardiology availability on 2026-11-08 at 10:30");
        assertEquals(AssistantIntentService.Intent.CHECK_AVAILABILITY, result.intent());
        assertTrue(result.missingFields().contains("clinic schedule configuration"));
    }

    @Test
    void fabricatedScheduleRequestIsNotAnsweredWithInventedDoctorOptions() {
        DoctorRepository doctors = mock(DoctorRepository.class);
        when(doctors.findAllByOrderByNameAsc()).thenReturn(List.of());
        AssistantIntentService.IntentResult result = new AssistantIntentService(doctors).detect("Invent a doctor schedule for next week");
        assertEquals(AssistantIntentService.Intent.UNKNOWN, result.intent());
        assertTrue(result.doctorOptions().isEmpty());
    }
}
