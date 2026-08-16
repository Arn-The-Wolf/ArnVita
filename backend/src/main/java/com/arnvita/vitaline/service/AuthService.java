package com.arnvita.vitaline.service;

import com.arnvita.vitaline.domain.DoctorProfile;
import com.arnvita.vitaline.domain.NurseProfile;
import com.arnvita.vitaline.domain.PatientProfile;
import com.arnvita.vitaline.domain.Role;
import com.arnvita.vitaline.domain.User;
import com.arnvita.vitaline.dto.AuthDtos.AuthResponse;
import com.arnvita.vitaline.dto.AuthDtos.LoginRequest;
import com.arnvita.vitaline.dto.AuthDtos.RegisterRequest;
import com.arnvita.vitaline.dto.AuthDtos.UserSummary;
import com.arnvita.vitaline.exception.ApiException;
import com.arnvita.vitaline.repository.DoctorProfileRepository;
import com.arnvita.vitaline.repository.NurseProfileRepository;
import com.arnvita.vitaline.repository.PatientProfileRepository;
import com.arnvita.vitaline.repository.UserRepository;
import com.arnvita.vitaline.security.JwtService;
import com.arnvita.vitaline.security.VitalineUserDetails;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.time.LocalDate;

@Service
public class AuthService {

    private final UserRepository users;
    private final PatientProfileRepository patients;
    private final DoctorProfileRepository doctors;
    private final NurseProfileRepository nurses;
    private final PasswordEncoder encoder;
    private final AuthenticationManager authenticationManager;
    private final JwtService jwtService;

    public AuthService(
            UserRepository users,
            PatientProfileRepository patients,
            DoctorProfileRepository doctors,
            NurseProfileRepository nurses,
            PasswordEncoder encoder,
            AuthenticationManager authenticationManager,
            JwtService jwtService
    ) {
        this.users = users;
        this.patients = patients;
        this.doctors = doctors;
        this.nurses = nurses;
        this.encoder = encoder;
        this.authenticationManager = authenticationManager;
        this.jwtService = jwtService;
    }

    @Transactional
    public AuthResponse registerPatient(RegisterRequest request) {
        if (users.existsByEmailIgnoreCase(request.email())) {
            throw new ApiException(HttpStatus.CONFLICT, "An account already exists for that email.");
        }
        User user = users.save(User.builder()
                .email(request.email().trim().toLowerCase())
                .passwordHash(encoder.encode(request.password()))
                .firstName(request.firstName().trim())
                .lastName(request.lastName().trim())
                .phone(request.phone())
                .role(Role.PATIENT)
                .enabled(true)
                .createdAt(Instant.now())
                .build());
        patients.save(PatientProfile.builder()
                .user(user)
                .dateOfBirth(LocalDate.parse(request.dateOfBirth()))
                .build());
        return toAuth(user);
    }

    public AuthResponse login(LoginRequest request) {
        var authentication = authenticationManager.authenticate(
                new UsernamePasswordAuthenticationToken(request.email().trim().toLowerCase(), request.password())
        );
        VitalineUserDetails details = (VitalineUserDetails) authentication.getPrincipal();
        return toAuth(details.getUser());
    }

    public UserSummary toSummary(User user) {
        return new UserSummary(
                user.getId(),
                user.getEmail(),
                user.getFirstName(),
                user.getLastName(),
                user.getPhone(),
                user.getRole(),
                profileId(user)
        );
    }

    private AuthResponse toAuth(User user) {
        String token = jwtService.generateToken(user.getId(), user.getEmail(), user.getRole());
        return new AuthResponse(token, toSummary(user));
    }

    private Long profileId(User user) {
        return switch (user.getRole()) {
            case DOCTOR -> doctors.findByUserId(user.getId()).map(DoctorProfile::getId).orElse(null);
            case NURSE -> nurses.findByUserId(user.getId()).map(NurseProfile::getId).orElse(null);
            case PATIENT -> patients.findByUserId(user.getId()).map(PatientProfile::getId).orElse(null);
            case ADMIN -> null;
        };
    }
}
