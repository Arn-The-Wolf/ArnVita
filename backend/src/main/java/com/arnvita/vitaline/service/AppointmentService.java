package com.arnvita.vitaline.service;

import com.arnvita.vitaline.domain.Appointment;
import com.arnvita.vitaline.domain.AppointmentStatus;
import com.arnvita.vitaline.domain.DoctorAvailability;
import com.arnvita.vitaline.domain.DoctorProfile;
import com.arnvita.vitaline.domain.PatientProfile;
import com.arnvita.vitaline.domain.Role;
import com.arnvita.vitaline.domain.TimeOffBlock;
import com.arnvita.vitaline.domain.User;
import com.arnvita.vitaline.dto.ApiDtos.AppointmentView;
import com.arnvita.vitaline.dto.ApiDtos.AvailabilityUpdateRequest;
import com.arnvita.vitaline.dto.ApiDtos.AvailabilityWindow;
import com.arnvita.vitaline.dto.ApiDtos.BookAppointmentRequest;
import com.arnvita.vitaline.dto.ApiDtos.DoctorView;
import com.arnvita.vitaline.dto.ApiDtos.SlotView;
import com.arnvita.vitaline.dto.ApiDtos.TimeOffRequest;
import com.arnvita.vitaline.dto.ApiDtos.TimeOffView;
import com.arnvita.vitaline.exception.ApiException;
import com.arnvita.vitaline.exception.SlotConflictException;
import com.arnvita.vitaline.repository.AppointmentRepository;
import com.arnvita.vitaline.repository.DoctorAvailabilityRepository;
import com.arnvita.vitaline.repository.DoctorProfileRepository;
import com.arnvita.vitaline.repository.PatientProfileRepository;
import com.arnvita.vitaline.repository.TimeOffBlockRepository;
import com.arnvita.vitaline.scheduling.AppointmentConflictDetector;
import com.arnvita.vitaline.scheduling.AppointmentConflictDetector.Window;
import com.arnvita.vitaline.scheduling.AppointmentConflictDetector.WorkingHours;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneId;
import java.time.temporal.ChronoUnit;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class AppointmentService {

    public static final ZoneId CLINIC_ZONE = ZoneId.of("America/New_York");

    private final AppointmentConflictDetector detector = new AppointmentConflictDetector();
    private final AppointmentRepository appointments;
    private final DoctorProfileRepository doctors;
    private final PatientProfileRepository patients;
    private final DoctorAvailabilityRepository availabilityRepository;
    private final TimeOffBlockRepository timeOffBlocks;

    public AppointmentService(
            AppointmentRepository appointments,
            DoctorProfileRepository doctors,
            PatientProfileRepository patients,
            DoctorAvailabilityRepository availabilityRepository,
            TimeOffBlockRepository timeOffBlocks
    ) {
        this.appointments = appointments;
        this.doctors = doctors;
        this.patients = patients;
        this.availabilityRepository = availabilityRepository;
        this.timeOffBlocks = timeOffBlocks;
    }

    public List<DoctorView> listDoctors() {
        return doctors.findAllEnabled().stream().map(this::toDoctorView).toList();
    }

    public List<AvailabilityWindow> getAvailability(Long doctorId) {
        requireDoctor(doctorId);
        return availabilityRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId).stream()
                .map(row -> new AvailabilityWindow(row.getDayOfWeek(), row.getStartTime(), row.getEndTime()))
                .toList();
    }

    @Transactional
    public List<AvailabilityWindow> replaceAvailability(Long doctorId, User actor, AvailabilityUpdateRequest request) {
        DoctorProfile doctor = requireDoctor(doctorId);
        assertCanManageDoctor(actor, doctor);
        availabilityRepository.deleteByDoctorId(doctorId);
        availabilityRepository.flush();
        for (AvailabilityWindow window : request.windows()) {
            availabilityRepository.save(DoctorAvailability.builder()
                    .doctor(doctor)
                    .dayOfWeek(window.dayOfWeek())
                    .startTime(window.startTime())
                    .endTime(window.endTime())
                    .build());
        }
        return getAvailability(doctorId);
    }

    public List<TimeOffView> listTimeOff(Long doctorId) {
        requireDoctor(doctorId);
        return timeOffBlocks.findByDoctorIdOrderByStartAtAsc(doctorId).stream()
                .map(block -> new TimeOffView(block.getId(), block.getStartAt(), block.getEndAt(), block.getReason()))
                .toList();
    }

    @Transactional
    public TimeOffView addTimeOff(Long doctorId, User actor, TimeOffRequest request) {
        DoctorProfile doctor = requireDoctor(doctorId);
        assertCanManageDoctor(actor, doctor);
        if (!request.endAt().isAfter(request.startAt())) {
            throw new ApiException(HttpStatus.BAD_REQUEST, "Time-off end must be after start.");
        }
        TimeOffBlock saved = timeOffBlocks.save(TimeOffBlock.builder()
                .doctor(doctor)
                .startAt(request.startAt())
                .endAt(request.endAt())
                .reason(request.reason())
                .build());
        return new TimeOffView(saved.getId(), saved.getStartAt(), saved.getEndAt(), saved.getReason());
    }

    @Transactional
    public void deleteTimeOff(Long doctorId, Long blockId, User actor) {
        DoctorProfile doctor = requireDoctor(doctorId);
        assertCanManageDoctor(actor, doctor);
        TimeOffBlock block = timeOffBlocks.findById(blockId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Time-off block not found."));
        if (!block.getDoctor().getId().equals(doctorId)) {
            throw new ApiException(HttpStatus.NOT_FOUND, "Time-off block not found.");
        }
        timeOffBlocks.delete(block);
    }

    public List<SlotView> openSlots(Long doctorId, LocalDate date) {
        DoctorProfile doctor = requireDoctor(doctorId);
        Instant from = date.atStartOfDay(CLINIC_ZONE).toInstant();
        Instant to = date.plusDays(1).atStartOfDay(CLINIC_ZONE).toInstant();
        List<Window> existing = appointments.findOverlapping(doctor.getId(), from, to).stream()
                .map(a -> new Window(a.getStartAt(), a.getEndAt()))
                .toList();
        List<Window> off = timeOffBlocks.findOverlapping(doctor.getId(), from, to).stream()
                .map(t -> new Window(t.getStartAt(), t.getEndAt()))
                .toList();
        return detector.generateOpenSlots(date, CLINIC_ZONE, workingHours(doctorId), off, existing).stream()
                .map(slot -> new SlotView(slot.start(), slot.end()))
                .toList();
    }

    @Transactional
    public AppointmentView book(User actor, BookAppointmentRequest request) {
        PatientProfile patient = resolvePatientForBooking(actor);
        DoctorProfile doctor = requireDoctor(request.doctorId());
        Instant start = request.startAt();
        Instant end = start.plus(AppointmentConflictDetector.SLOT_MINUTES, ChronoUnit.MINUTES);

        List<WorkingHours> hours = workingHours(doctor.getId());
        List<Window> off = timeOffBlocks.findOverlapping(doctor.getId(), start, end).stream()
                .map(t -> new Window(t.getStartAt(), t.getEndAt()))
                .toList();

        List<Appointment> locked = appointments.findOverlappingForUpdate(doctor.getId(), start, end);
        List<Window> existing = locked.stream().map(a -> new Window(a.getStartAt(), a.getEndAt())).toList();

        detector.detect(start, end, CLINIC_ZONE, hours, off, existing)
                .ifPresent(message -> {
                    throw new SlotConflictException(message);
                });

        Appointment saved = appointments.save(Appointment.builder()
                .patient(patient)
                .doctor(doctor)
                .startAt(start)
                .endAt(end)
                .status(AppointmentStatus.SCHEDULED)
                .reason(request.reason().trim())
                .createdAt(Instant.now())
                .build());
        return toView(saved);
    }

    @Transactional
    public AppointmentView updateStatus(Long appointmentId, User actor, AppointmentStatus status) {
        Appointment appointment = appointments.findDetailedById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found."));
        assertCanMutateAppointment(actor, appointment);
        if (status == AppointmentStatus.NO_SHOW && actor.getRole() == Role.PATIENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Patients cannot mark a visit as a no-show.");
        }
        if (status == AppointmentStatus.COMPLETED && actor.getRole() == Role.PATIENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Patients cannot complete a visit.");
        }
        appointment.setStatus(status);
        return toView(appointments.save(appointment));
    }

    public List<AppointmentView> myAppointments(User actor) {
        return switch (actor.getRole()) {
            case PATIENT -> {
                PatientProfile patient = patients.findByUserId(actor.getId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found."));
                yield appointments.findByPatientId(patient.getId()).stream().map(this::toView).toList();
            }
            case DOCTOR -> {
                DoctorProfile doctor = doctors.findByUserId(actor.getId())
                        .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor profile not found."));
                LocalDate today = LocalDate.now(CLINIC_ZONE);
                yield appointments.findByDoctorAndRange(
                        doctor.getId(),
                        today.minusDays(1).atStartOfDay(CLINIC_ZONE).toInstant(),
                        today.plusDays(14).atStartOfDay(CLINIC_ZONE).toInstant()
                ).stream().map(this::toView).toList();
            }
            case NURSE, ADMIN -> appointments.findInRange(
                    LocalDate.now(CLINIC_ZONE).minusDays(1).atStartOfDay(CLINIC_ZONE).toInstant(),
                    LocalDate.now(CLINIC_ZONE).plusDays(14).atStartOfDay(CLINIC_ZONE).toInstant()
            ).stream().map(this::toView).toList();
        };
    }

    public List<AppointmentView> clinicRange(Instant from, Instant to) {
        return appointments.findInRange(from, to).stream().map(this::toView).toList();
    }

    public AppointmentView get(Long id, User actor) {
        Appointment appointment = appointments.findDetailedById(id)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found."));
        assertCanViewAppointment(actor, appointment);
        return toView(appointment);
    }

    private PatientProfile resolvePatientForBooking(User actor) {
        if (actor.getRole() != Role.PATIENT) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only patients can book appointments for themselves.");
        }
        return patients.findByUserId(actor.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient profile not found."));
    }

    private DoctorProfile requireDoctor(Long doctorId) {
        return doctors.findById(doctorId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Doctor not found."));
    }

    private List<WorkingHours> workingHours(Long doctorId) {
        return availabilityRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId).stream()
                .map(row -> new WorkingHours(DayOfWeek.of(row.getDayOfWeek()), row.getStartTime(), row.getEndTime()))
                .toList();
    }

    private void assertCanManageDoctor(User actor, DoctorProfile doctor) {
        if (actor.getRole() == Role.ADMIN) {
            return;
        }
        if (actor.getRole() == Role.DOCTOR && doctor.getUser().getId().equals(actor.getId())) {
            return;
        }
        throw new ApiException(HttpStatus.FORBIDDEN, "You cannot change this doctor's schedule.");
    }

    private void assertCanViewAppointment(User actor, Appointment appointment) {
        switch (actor.getRole()) {
            case ADMIN, NURSE -> {
            }
            case DOCTOR -> {
                if (!appointment.getDoctor().getUser().getId().equals(actor.getId())) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "You can only view your own appointments.");
                }
            }
            case PATIENT -> {
                if (!appointment.getPatient().getUser().getId().equals(actor.getId())) {
                    throw new ApiException(HttpStatus.FORBIDDEN, "You can only view your own appointments.");
                }
            }
        }
    }

    private void assertCanMutateAppointment(User actor, Appointment appointment) {
        assertCanViewAppointment(actor, appointment);
    }

    public AppointmentView toView(Appointment appointment) {
        return new AppointmentView(
                appointment.getId(),
                appointment.getPatient().getId(),
                appointment.getPatient().getUser().fullName(),
                appointment.getDoctor().getId(),
                appointment.getDoctor().getUser().fullName(),
                appointment.getDoctor().getSpecialty(),
                appointment.getStartAt(),
                appointment.getEndAt(),
                appointment.getStatus(),
                appointment.getReason()
        );
    }

    public DoctorView toDoctorView(DoctorProfile doctor) {
        return new DoctorView(
                doctor.getId(),
                doctor.getUser().getId(),
                doctor.getUser().fullName(),
                doctor.getSpecialty(),
                doctor.getBio(),
                doctor.getLicenseNumber()
        );
    }
}
