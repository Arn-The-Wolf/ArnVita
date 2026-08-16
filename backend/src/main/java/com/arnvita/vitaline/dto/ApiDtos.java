package com.arnvita.vitaline.dto;

import com.arnvita.vitaline.domain.AppointmentStatus;
import com.arnvita.vitaline.domain.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.util.List;

public class ApiDtos {

    public record BookAppointmentRequest(
            @NotNull Long doctorId,
            @NotNull Instant startAt,
            @NotBlank String reason
    ) {
    }

    public record StatusUpdateRequest(@NotNull AppointmentStatus status) {
    }

    public record AppointmentView(
            Long id,
            Long patientId,
            String patientName,
            Long doctorId,
            String doctorName,
            String specialty,
            Instant startAt,
            Instant endAt,
            AppointmentStatus status,
            String reason
    ) {
    }

    public record DoctorView(
            Long id,
            Long userId,
            String name,
            String specialty,
            String bio,
            String licenseNumber
    ) {
    }

    public record AvailabilityWindow(int dayOfWeek, LocalTime startTime, LocalTime endTime) {
    }

    public record AvailabilityUpdateRequest(@NotNull List<AvailabilityWindow> windows) {
    }

    public record TimeOffRequest(@NotNull Instant startAt, @NotNull Instant endAt, String reason) {
    }

    public record TimeOffView(Long id, Instant startAt, Instant endAt, String reason) {
    }

    public record SlotView(Instant startAt, Instant endAt) {
    }

    public record HistoryCreateRequest(@NotBlank String title, @NotBlank String body) {
    }

    public record HistoryView(Long id, String title, String body, Instant createdAt, String authorName, Role authorRole) {
    }

    public record NoteCreateRequest(@NotBlank String body) {
    }

    public record NoteView(Long id, String body, Instant createdAt, String authorName, Role authorRole) {
    }

    public record PrescriptionCreateRequest(
            @NotBlank String medication,
            @NotBlank String dosage,
            @NotBlank String instructions,
            Long supersedesId
    ) {
    }

    public record PrescriptionView(
            Long id,
            String medication,
            String dosage,
            String instructions,
            Instant createdAt,
            String doctorName,
            Long supersedesId
    ) {
    }

    public record PatientView(
            Long id,
            Long userId,
            String name,
            String email,
            String phone,
            LocalDate dateOfBirth,
            String bloodType,
            String emergencyContactName,
            String emergencyContactPhone,
            String insuranceNumber
    ) {
    }

    public record AdminUserCreateRequest(
            @Email @NotBlank String email,
            @NotBlank String password,
            @NotBlank String firstName,
            @NotBlank String lastName,
            String phone,
            @NotNull Role role,
            String specialty,
            String bio,
            String licenseNumber,
            String department,
            String dateOfBirth
    ) {
    }

    public record UserAdminView(
            Long id,
            String email,
            String firstName,
            String lastName,
            String phone,
            Role role,
            boolean enabled,
            Instant createdAt
    ) {
    }

    public record AnalyticsView(
            long appointmentsThisWeek,
            long completedThisWeek,
            long cancelledThisWeek,
            long noShowsThisWeek,
            double noShowRate,
            long scheduledToday
    ) {
    }
}
