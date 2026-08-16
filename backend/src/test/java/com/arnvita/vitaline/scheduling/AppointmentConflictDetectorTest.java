package com.arnvita.vitaline.scheduling;

import org.junit.jupiter.api.Test;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;

class AppointmentConflictDetectorTest {

    private static final ZoneId ZONE = ZoneId.of("America/New_York");
    private final AppointmentConflictDetector detector = new AppointmentConflictDetector();
    private final List<AppointmentConflictDetector.WorkingHours> weekdays = List.of(
            new AppointmentConflictDetector.WorkingHours(DayOfWeek.MONDAY, LocalTime.of(9, 0), LocalTime.of(17, 0)),
            new AppointmentConflictDetector.WorkingHours(DayOfWeek.TUESDAY, LocalTime.of(9, 0), LocalTime.of(17, 0))
    );

    @Test
    void overlappingWindowsAreDetected() {
        Instant start = Instant.parse("2030-03-04T14:00:00Z");
        Instant end = Instant.parse("2030-03-04T14:30:00Z");
        var existing = List.of(new AppointmentConflictDetector.Window(
                Instant.parse("2030-03-04T14:15:00Z"),
                Instant.parse("2030-03-04T14:45:00Z")
        ));

        assertThat(detector.detect(start, end, ZONE, weekdays, List.of(), existing))
                .contains("This slot is already booked for the selected doctor.");
    }

    @Test
    void adjacentSlotsDoNotConflict() {
        Instant start = Instant.parse("2030-03-04T14:30:00Z");
        Instant end = Instant.parse("2030-03-04T15:00:00Z");
        var existing = List.of(new AppointmentConflictDetector.Window(
                Instant.parse("2030-03-04T14:00:00Z"),
                Instant.parse("2030-03-04T14:30:00Z")
        ));

        assertThat(detector.detect(start, end, ZONE, weekdays, List.of(), existing)).isEmpty();
    }

    @Test
    void timeOffBlocksTheSlot() {
        LocalDate monday = LocalDate.of(2030, 3, 4);
        Instant start = monday.atTime(10, 0).atZone(ZONE).toInstant();
        Instant end = monday.atTime(10, 30).atZone(ZONE).toInstant();
        var off = List.of(new AppointmentConflictDetector.Window(
                monday.atTime(9, 0).atZone(ZONE).toInstant(),
                monday.atTime(12, 0).atZone(ZONE).toInstant()
        ));

        assertThat(detector.detect(start, end, ZONE, weekdays, off, List.of()))
                .contains("Doctor is on time off during this slot.");
    }

    @Test
    void weekendIsOutsideWorkingHours() {
        LocalDate saturday = LocalDate.of(2030, 3, 9);
        Instant start = saturday.atTime(10, 0).atZone(ZONE).toInstant();
        Instant end = saturday.atTime(10, 30).atZone(ZONE).toInstant();

        assertThat(detector.detect(start, end, ZONE, weekdays, List.of(), List.of()))
                .contains("Requested time is outside the doctor's working hours.");
    }

    @Test
    void openSlotGenerationSkipsBookedAndOffTime() {
        LocalDate monday = LocalDate.of(2030, 3, 4);
        var booked = List.of(new AppointmentConflictDetector.Window(
                monday.atTime(9, 0).atZone(ZONE).toInstant(),
                monday.atTime(9, 30).atZone(ZONE).toInstant()
        ));
        var off = List.of(new AppointmentConflictDetector.Window(
                monday.atTime(12, 0).atZone(ZONE).toInstant(),
                monday.atTime(17, 0).atZone(ZONE).toInstant()
        ));

        var slots = detector.generateOpenSlots(monday, ZONE, weekdays, off, booked);

        assertThat(slots).isNotEmpty();
        assertThat(slots).noneMatch(slot -> slot.start().equals(monday.atTime(9, 0).atZone(ZONE).toInstant()));
        assertThat(slots).noneMatch(slot -> !slot.start().isBefore(monday.atTime(12, 0).atZone(ZONE).toInstant()));
    }
}
