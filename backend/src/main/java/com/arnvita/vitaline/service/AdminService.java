package com.arnvita.vitaline.service;

import com.arnvita.vitaline.domain.DoctorAvailability;
import com.arnvita.vitaline.domain.DoctorProfile;
import com.arnvita.vitaline.domain.NurseProfile;
import com.arnvita.vitaline.domain.PatientProfile;
import com.arnvita.vitaline.domain.Role;
import com.arnvita.vitaline.domain.User;
import com.arnvita.vitaline.dto.ApiDtos.AdminUserCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.AnalyticsView;
import com.arnvita.vitaline.dto.ApiDtos.UserAdminView;
import com.arnvita.vitaline.exception.ApiException;
import com.arnvita.vitaline.repository.AppointmentRepository;
import com.arnvita.vitaline.repository.DoctorAvailabilityRepository;
import com.arnvita.vitaline.repository.DoctorProfileRepository;
import com.arnvita.vitaline.repository.NurseProfileRepository;
import com.arnvita.vitaline.repository.PatientProfileRepository;
import com.arnvita.vitaline.repository.UserRepository;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.temporal.TemporalAdjusters;
import java.util.List;

import static com.arnvita.vitaline.domain.AppointmentStatus.CANCELLED;
import static com.arnvita.vitaline.domain.AppointmentStatus.COMPLETED;
import static com.arnvita.vitaline.domain.AppointmentStatus.NO_SHOW;
import static com.arnvita.vitaline.domain.AppointmentStatus.SCHEDULED;
import static com.arnvita.vitaline.service.AppointmentService.CLINIC_ZONE;

@Service
public class AdminService {

    private final UserRepository users;
    private final DoctorProfileRepository doctors;
    private final NurseProfileRepository nurses;
    private final PatientProfileRepository patients;
    private final DoctorAvailabilityRepository availability;
    private final AppointmentRepository appointments;
    private final PasswordEncoder encoder;

    public AdminService(
            UserRepository users,
            DoctorProfileRepository doctors,
            NurseProfileRepository nurses,
            PatientProfileRepository patients,
            DoctorAvailabilityRepository availability,
            AppointmentRepository appointments,
            PasswordEncoder encoder
    ) {
        this.users = users;
        this.doctors = doctors;
        this.nurses = nurses;
        this.patients = patients;
        this.availability = availability;
        this.appointments = appointments;
        this.encoder = encoder;
    }

    public List<UserAdminView> listUsers() {
        return users.findAll().stream().map(this::toView).toList();
    }

    @Transactional
    public UserAdminView createUser(AdminUserCreateRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account already exists for that email.");
        }
        User user = users.save(User.builder()
                .email(request.email().trim().toLowerCase())
                .passwordHash(encoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .phone(request.phone())
                .role(request.role())
                .enabled(true)
                .createdAt(Instant.now())
                .build());
        switch (request.role()) {
            case DOCTOR -> {
                DoctorProfile doctor = doctors.save(DoctorProfile.builder()
                        .user(user)
                        .specialty(request.specialty() == null ? "General Practice" : request.specialty())
                        .bio(request.bio())
                        .licenseNumber(request.licenseNumber())
                        .build());
                seedDefaultHours(doctor);
            }
            case NURSE -> nurses.save(NurseProfile.builder()
                    .user(user)
                    .department(request.department() == null ? "Floor" : request.department())
                    .build());
            case PATIENT -> patients.save(PatientProfile.builder()
                    .user(user)
                    .dateOfBirth(request.dateOfBirth() == null ? LocalDate.of(1990, 1, 1) : LocalDate.parse(request.dateOfBirth()))
                    .build());
            case ADMIN -> {
            }
        }
        return toView(user);
    }

    @Transactional
    public UserAdminView setEnabled(Long userId, boolean enabled) {
        User user = users.findById(userId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "User not found."));
        user.setEnabled(enabled);
        return toView(users.save(user));
    }

    public AnalyticsView analytics() {
        LocalDate today = LocalDate.now(CLINIC_ZONE);
        LocalDate weekStart = today.with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));
        Instant from = weekStart.atStartOfDay(CLINIC_ZONE).toInstant();
        Instant to = weekStart.plusWeeks(1).atStartOfDay(CLINIC_ZONE).toInstant();
        Instant dayStart = today.atStartOfDay(CLINIC_ZONE).toInstant();
        Instant dayEnd = today.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();

        long total = appointments.countByStartAtGreaterThanEqualAndStartAtLessThan(from, to);
        long completed = appointments.countByStartAtGreaterThanEqualAndStartAtLessThanAndStatus(from, to, COMPLETED);
        long cancelled = appointments.countByStartAtGreaterThanEqualAndStartAtLessThanAndStatus(from, to, CANCELLED);
        long noShows = appointments.countByStartAtGreaterThanEqualAndStartAtLessThanAndStatus(from, to, NO_SHOW);
        long keptOrMissed = completed + noShows;
        double rate = keptOrMissed == 0 ? 0 : (noShows * 100.0) / keptOrMissed;
        long scheduledToday = appointments.countByStartAtGreaterThanEqualAndStartAtLessThanAndStatus(dayStart, dayEnd, SCHEDULED)
                + appointments.countByStartAtGreaterThanEqualAndStartAtLessThanAndStatus(dayStart, dayEnd, COMPLETED);

        return new AnalyticsView(total, completed, cancelled, noShows, Math.round(rate * 10.0) / 10.0, scheduledToday);
    }

    private void seedDefaultHours(DoctorProfile doctor) {
        for (int day = 1; day <= 5; day++) {
            availability.save(DoctorAvailability.builder()
                    .doctor(doctor)
                    .dayOfWeek(day)
                    .startTime(LocalTime.of(9, 0))
                    .endTime(LocalTime.of(17, 0))
                    .build());
        }
    }

    private UserAdminView toView(User user) {
        return new UserAdminView(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getRole(),
                user.isEnabled(),
                user.getCreatedAt()
        );
    }
}
