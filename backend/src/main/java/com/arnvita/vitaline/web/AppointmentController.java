package com.arnvita.vitaline.web;

import com.arnvita.vitaline.domain.AppointmentStatus;
import com.arnvita.vitaline.dto.ApiDtos.AppointmentView;
import com.arnvita.vitaline.dto.ApiDtos.AvailabilityUpdateRequest;
import com.arnvita.vitaline.dto.ApiDtos.AvailabilityWindow;
import com.arnvita.vitaline.dto.ApiDtos.BookAppointmentRequest;
import com.arnvita.vitaline.dto.ApiDtos.DoctorView;
import com.arnvita.vitaline.dto.ApiDtos.SlotView;
import com.arnvita.vitaline.dto.ApiDtos.StatusUpdateRequest;
import com.arnvita.vitaline.dto.ApiDtos.TimeOffRequest;
import com.arnvita.vitaline.dto.ApiDtos.TimeOffView;
import com.arnvita.vitaline.security.CurrentUser;
import com.arnvita.vitaline.service.AppointmentService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PatchMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

@RestController
@Tag(name = "Appointments & schedule")
public class AppointmentController {

    private final AppointmentService appointmentService;

    public AppointmentController(AppointmentService appointmentService) {
        this.appointmentService = appointmentService;
    }

    @GetMapping("/api/doctors")
    @Operation(summary = "List clinic doctors")
    public List<DoctorView> doctors() {
        return appointmentService.listDoctors();
    }

    @GetMapping("/api/doctors/{doctorId}/availability")
    public List<AvailabilityWindow> availability(@PathVariable Long doctorId) {
        return appointmentService.getAvailability(doctorId);
    }

    @PutMapping("/api/doctors/{doctorId}/availability")
    public List<AvailabilityWindow> replaceAvailability(
            @PathVariable Long doctorId,
            @Valid @RequestBody AvailabilityUpdateRequest request
    ) {
        return appointmentService.replaceAvailability(doctorId, CurrentUser.require(), request);
    }

    @GetMapping("/api/doctors/{doctorId}/time-off")
    public List<TimeOffView> timeOff(@PathVariable Long doctorId) {
        return appointmentService.listTimeOff(doctorId);
    }

    @PostMapping("/api/doctors/{doctorId}/time-off")
    @ResponseStatus(HttpStatus.CREATED)
    public TimeOffView addTimeOff(@PathVariable Long doctorId, @Valid @RequestBody TimeOffRequest request) {
        return appointmentService.addTimeOff(doctorId, CurrentUser.require(), request);
    }

    @DeleteMapping("/api/doctors/{doctorId}/time-off/{blockId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteTimeOff(@PathVariable Long doctorId, @PathVariable Long blockId) {
        appointmentService.deleteTimeOff(doctorId, blockId, CurrentUser.require());
    }

    @GetMapping("/api/doctors/{doctorId}/slots")
    @Operation(summary = "Open 30-minute slots for a doctor on a given date")
    public List<SlotView> slots(
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date
    ) {
        return appointmentService.openSlots(doctorId, date);
    }

    @GetMapping("/api/appointments")
    public List<AppointmentView> mine() {
        return appointmentService.myAppointments(CurrentUser.require());
    }

    @GetMapping("/api/appointments/{id}")
    public AppointmentView one(@PathVariable Long id) {
        return appointmentService.get(id, CurrentUser.require());
    }

    @PostMapping("/api/appointments")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Book an appointment. Returns 409 if the slot is taken.")
    public AppointmentView book(@Valid @RequestBody BookAppointmentRequest request) {
        return appointmentService.book(CurrentUser.require(), request);
    }

    @PatchMapping("/api/appointments/{id}/status")
    public AppointmentView status(@PathVariable Long id, @Valid @RequestBody StatusUpdateRequest request) {
        AppointmentStatus status = request.status();
        return appointmentService.updateStatus(id, CurrentUser.require(), status);
    }
}
