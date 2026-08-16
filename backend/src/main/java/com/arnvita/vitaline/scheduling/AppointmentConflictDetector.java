package com.arnvita.vitaline.scheduling;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

/**
 * Pure scheduling rules used by booking. Kept free of Spring so conflict
 * detection can be proven with ordinary unit tests.
 */
public final class AppointmentConflictDetector {

    public static final int SLOT_MINUTES = 30;

    public record Window(Instant start, Instant end) {
        public boolean overlaps(Window other) {
            return start.isBefore(other.end) && end.isAfter(other.start);
        }
    }

    public record WorkingHours(DayOfWeek dayOfWeek, LocalTime start, LocalTime end) {
    }

    public Optional<String> detect(
            Instant start,
            Instant end,
            ZoneId clinicZone,
            List<WorkingHours> weeklyHours,
            List<Window> timeOff,
            List<Window> existingAppointments
    ) {
        if (!end.isAfter(start)) {
            return Optional.of("Appointment end must be after start.");
        }
        if (start.isBefore(Instant.now().minusSeconds(60))) {
            return Optional.of("Appointments cannot be booked in the past.");
        }

        LocalDate date = LocalDate.ofInstant(start, clinicZone);
        LocalTime startTime = LocalTime.ofInstant(start, clinicZone);
        LocalTime endTime = LocalTime.ofInstant(end, clinicZone);
        DayOfWeek day = date.getDayOfWeek();

        boolean insideHours = weeklyHours.stream()
                .filter(hours -> hours.dayOfWeek() == day)
                .anyMatch(hours -> !startTime.isBefore(hours.start()) && !endTime.isAfter(hours.end()));
        if (!insideHours) {
            return Optional.of("Requested time is outside the doctor's working hours.");
        }

        Window requested = new Window(start, end);
        if (timeOff.stream().anyMatch(requested::overlaps)) {
            return Optional.of("Doctor is on time off during this slot.");
        }
        if (existingAppointments.stream().anyMatch(requested::overlaps)) {
            return Optional.of("This slot is already booked for the selected doctor.");
        }
        return Optional.empty();
    }

    public List<Window> generateOpenSlots(
            LocalDate date,
            ZoneId clinicZone,
            List<WorkingHours> weeklyHours,
            List<Window> timeOff,
            List<Window> existingAppointments
    ) {
        List<Window> slots = new ArrayList<>();
        DayOfWeek day = date.getDayOfWeek();
        List<WorkingHours> hoursForDay = weeklyHours.stream()
                .filter(hours -> hours.dayOfWeek() == day)
                .toList();
        Instant now = Instant.now();

        for (WorkingHours hours : hoursForDay) {
            LocalTime cursor = hours.start();
            while (cursor.plusMinutes(SLOT_MINUTES).compareTo(hours.end()) <= 0) {
                Instant start = date.atTime(cursor).atZone(clinicZone).toInstant();
                Instant end = date.atTime(cursor.plusMinutes(SLOT_MINUTES)).atZone(clinicZone).toInstant();
                Window slot = new Window(start, end);
                boolean free = start.isAfter(now)
                        && timeOff.stream().noneMatch(slot::overlaps)
                        && existingAppointments.stream().noneMatch(slot::overlaps);
                if (free) {
                    slots.add(slot);
                }
                cursor = cursor.plusMinutes(SLOT_MINUTES);
            }
        }
        return slots;
    }
}
