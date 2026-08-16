package com.arnvita.vitaline.web;

import com.arnvita.vitaline.dto.AuthDtos.AuthResponse;
import com.arnvita.vitaline.dto.AuthDtos.LoginRequest;
import com.arnvita.vitaline.dto.AuthDtos.RegisterRequest;
import com.arnvita.vitaline.dto.AuthDtos.UserSummary;
import com.arnvita.vitaline.security.CurrentUser;
import com.arnvita.vitaline.service.AuthService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/auth")
@Tag(name = "Auth")
public class AuthController {

    private final AuthService authService;

    public AuthController(AuthService authService) {
        this.authService = authService;
    }

    @PostMapping("/register")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Register a new patient account")
    public AuthResponse register(@Valid @RequestBody RegisterRequest request) {
        return authService.registerPatient(request);
    }

    @PostMapping("/login")
    @Operation(summary = "Sign in and receive a JWT")
    public AuthResponse login(@Valid @RequestBody LoginRequest request) {
        return authService.login(request);
    }

    @GetMapping("/me")
    @Operation(summary = "Current authenticated user")
    public UserSummary me() {
        return authService.toSummary(CurrentUser.require());
    }
}
