package com.arnvita.vitaline.web;

import com.arnvita.vitaline.dto.ApiDtos.AdminUserCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.AnalyticsView;
import com.arnvita.vitaline.dto.ApiDtos.AppointmentView;
import com.arnvita.vitaline.dto.ApiDtos.UserAdminView;
import com.arnvita.vitaline.service.AdminService;
import com.arnvita.vitaline.service.AppointmentService;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.Instant;
import java.time.LocalDate;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/admin")
@Tag(name = "Admin")
public class AdminController {

    private final AdminService adminService;
    private final AppointmentService appointmentService;

    public AdminController(AdminService adminService, AppointmentService appointmentService) {
        this.adminService = adminService;
        this.appointmentService = appointmentService;
    }

    @GetMapping("/users")
    public List<UserAdminView> users() {
        return adminService.listUsers();
    }

    @PostMapping("/users")
    @ResponseStatus(HttpStatus.CREATED)
    public UserAdminView create(@Valid @RequestBody AdminUserCreateRequest request) {
        return adminService.createUser(request);
    }

    @PatchMapping("/users/{id}")
    public UserAdminView enabled(@PathVariable Long id, @RequestBody Map<String, Boolean> body) {
        Boolean enabled = body.get("enabled");
        if (enabled == null) {
            throw new IllegalArgumentException("Field 'enabled' is required.");
        }
        return adminService.setEnabled(id, enabled);
    }

    @GetMapping("/analytics")
    public AnalyticsView analytics() {
        return adminService.analytics();
    }

    @GetMapping("/appointments")
    public List<AppointmentView> calendar(
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate from,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate to
    ) {
        Instant start = from.atStartOfDay(AppointmentService.CLINIC_ZONE).toInstant();
        Instant end = to.plusDays(1).atStartOfDay(AppointmentService.CLINIC_ZONE).toInstant();
        return appointmentService.clinicRange(start, end);
    }
}
