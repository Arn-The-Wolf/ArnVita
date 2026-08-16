package com.arnvita.vitaline.web;

import com.arnvita.vitaline.TestcontainersConfiguration;
import com.arnvita.vitaline.domain.DoctorAvailability;
import com.arnvita.vitaline.domain.DoctorProfile;
import com.arnvita.vitaline.domain.PatientProfile;
import com.arnvita.vitaline.domain.Role;
import com.arnvita.vitaline.domain.User;
import com.arnvita.vitaline.repository.DoctorAvailabilityRepository;
import com.arnvita.vitaline.repository.DoctorProfileRepository;
import com.arnvita.vitaline.repository.PatientProfileRepository;
import com.arnvita.vitaline.repository.UserRepository;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.time.temporal.TemporalAdjusters;
import java.time.DayOfWeek;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Import(TestcontainersConfiguration.class)
class AuthAndBookingIT {

    @Autowired
    MockMvc mockMvc;
    @Autowired
    ObjectMapper objectMapper;
    @Autowired
    UserRepository users;
    @Autowired
    DoctorProfileRepository doctors;
    @Autowired
    PatientProfileRepository patients;
    @Autowired
    DoctorAvailabilityRepository availability;
    @Autowired
    PasswordEncoder encoder;

    private Long doctorId;
    private Instant slotStart;

    @BeforeEach
    void seedClinic() {
        availability.deleteAll();
        doctors.deleteAll();
        patients.deleteAll();
        users.deleteAll();

        String hash = encoder.encode("ClinicDemo!23");
        Instant now = Instant.now();

        users.save(User.builder()
                .email("admin@test.clinic")
                .passwordHash(hash)
                .firstName("Ada")
                .lastName("Admin")
                .role(Role.ADMIN)
                .enabled(true)
                .createdAt(now)
                .build());

        User doctorUser = users.save(User.builder()
                .email("doc@test.clinic")
                .passwordHash(hash)
                .firstName("Dana")
                .lastName("Doctor")
                .role(Role.DOCTOR)
                .enabled(true)
                .createdAt(now)
                .build());
        DoctorProfile doctor = doctors.save(DoctorProfile.builder()
                .user(doctorUser)
                .specialty("Internal Medicine")
                .build());
        doctorId = doctor.getId();
        for (int day = 1; day <= 5; day++) {
            availability.save(DoctorAvailability.builder()
                    .doctor(doctor)
                    .dayOfWeek(day)
                    .startTime(LocalTime.of(9, 0))
                    .endTime(LocalTime.of(17, 0))
                    .build());
        }

        User patientUser = users.save(User.builder()
                .email("pat@test.clinic")
                .passwordHash(hash)
                .firstName("Pat")
                .lastName("Patient")
                .role(Role.PATIENT)
                .enabled(true)
                .createdAt(now)
                .build());
        patients.save(PatientProfile.builder()
                .user(patientUser)
                .dateOfBirth(LocalDate.of(1990, 1, 15))
                .build());

        ZoneId zone = ZoneId.of("America/New_York");
        LocalDate nextWeekday = LocalDate.now(zone).with(TemporalAdjusters.next(DayOfWeek.MONDAY));
        slotStart = nextWeekday.atTime(10, 0).atZone(zone).toInstant().truncatedTo(ChronoUnit.MINUTES);
    }

    @Test
    void jwtLoginIssuesTokenAndProtectsRoutes() throws Exception {
        mockMvc.perform(get("/api/auth/me"))
                .andExpect(status().isUnauthorized());

        mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"pat@test.clinic","password":"wrong"}
                                """))
                .andExpect(status().isUnauthorized());

        String token = login("pat@test.clinic");
        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer " + token))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.email").value("pat@test.clinic"))
                .andExpect(jsonPath("$.role").value("PATIENT"));

        mockMvc.perform(get("/api/auth/me").header("Authorization", "Bearer not-a-real-token"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void doubleBookingTheSameDoctorSlotIsRejected() throws Exception {
        String token = login("pat@test.clinic");
        String body = """
                {"doctorId": %d, "startAt": "%s", "reason": "Chest tightness"}
                """.formatted(doctorId, slotStart);

        MvcResult first = mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isCreated())
                .andReturn();

        JsonNode created = objectMapper.readTree(first.getResponse().getContentAsString());
        assertThat(created.get("id").asLong()).isPositive();

        mockMvc.perform(post("/api/appointments")
                        .header("Authorization", "Bearer " + token)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(body))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.message").value("This slot is already booked for the selected doctor."));
    }

    private String login(String email) throws Exception {
        MvcResult result = mockMvc.perform(post("/api/auth/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"email":"%s","password":"ClinicDemo!23"}
                                """.formatted(email)))
                .andExpect(status().isOk())
                .andReturn();
        return objectMapper.readTree(result.getResponse().getContentAsString()).get("token").asText();
    }
}
