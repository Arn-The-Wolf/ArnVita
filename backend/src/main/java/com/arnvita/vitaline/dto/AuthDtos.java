package com.arnvita.vitaline.dto;

import com.arnvita.vitaline.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public class AuthDtos {

    public record RegisterRequest(
            @Email @NotBlank String email,
            @NotBlank @Size(min = 8, max = 72) String password,
            @NotBlank String firstName,
            @NotBlank String lastName,
            String phone,
            @NotBlank String dateOfBirth
    ) {
    }

    public record LoginRequest(
            @Email @NotBlank String email,
            @NotBlank String password
    ) {
    }

    public record AuthResponse(String token, UserSummary user) {
    }

    public record UserSummary(
            Long id,
            String email,
            String firstName,
            String lastName,
            String phone,
            Role role,
            Long profileId
    ) {
    }
}
