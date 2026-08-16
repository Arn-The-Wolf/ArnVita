package com.arnvita.vitaline.service;

import com.arnvita.vitaline.domain.Appointment;
import com.arnvita.vitaline.domain.MedicalHistoryEntry;
import com.arnvita.vitaline.domain.PatientProfile;
import com.arnvita.vitaline.domain.Prescription;
import com.arnvita.vitaline.domain.Role;
import com.arnvita.vitaline.domain.User;
import com.arnvita.vitaline.domain.VisitNote;
import com.arnvita.vitaline.dto.ApiDtos.HistoryCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.HistoryView;
import com.arnvita.vitaline.dto.ApiDtos.NoteCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.NoteView;
import com.arnvita.vitaline.dto.ApiDtos.PatientView;
import com.arnvita.vitaline.dto.ApiDtos.PrescriptionCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.PrescriptionView;
import com.arnvita.vitaline.exception.ApiException;
import com.arnvita.vitaline.repository.AppointmentRepository;
import com.arnvita.vitaline.repository.DoctorProfileRepository;
import com.arnvita.vitaline.repository.MedicalHistoryEntryRepository;
import com.arnvita.vitaline.repository.PatientProfileRepository;
import com.arnvita.vitaline.repository.PrescriptionRepository;
import com.arnvita.vitaline.repository.VisitNoteRepository;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.Instant;
import java.util.List;

@Service
@Transactional(readOnly = true)
public class PatientRecordService {

    private final PatientProfileRepository patients;
    private final AppointmentRepository appointments;
    private final MedicalHistoryEntryRepository history;
    private final VisitNoteRepository notes;
    private final PrescriptionRepository prescriptions;
    private final DoctorProfileRepository doctors;

    public PatientRecordService(
            PatientProfileRepository patients,
            AppointmentRepository appointments,
            MedicalHistoryEntryRepository history,
            VisitNoteRepository notes,
            PrescriptionRepository prescriptions,
            DoctorProfileRepository doctors
    ) {
        this.patients = patients;
        this.appointments = appointments;
        this.history = history;
        this.notes = notes;
        this.prescriptions = prescriptions;
        this.doctors = doctors;
    }

    public List<PatientView> listPatients(User actor) {
        assertClinician(actor);
        return patients.findAllWithUser().stream().map(this::toPatientView).toList();
    }

    public PatientView getPatient(Long patientId, User actor) {
        PatientProfile patient = requirePatient(patientId);
        assertCanViewPatient(actor, patient);
        return toPatientView(patient);
    }

    public List<HistoryView> history(Long patientId, User actor) {
        PatientProfile patient = requirePatient(patientId);
        assertCanViewPatient(actor, patient);
        return history.findByPatientIdOrderByCreatedAtDesc(patientId).stream().map(this::toHistory).toList();
    }

    @Transactional
    public HistoryView addHistory(Long patientId, User actor, HistoryCreateRequest request) {
        PatientProfile patient = requirePatient(patientId);
        assertClinician(actor);
        MedicalHistoryEntry saved = history.save(MedicalHistoryEntry.builder()
                .patient(patient)
                .author(actor)
                .title(request.title().trim())
                .body(request.body().trim())
                .createdAt(Instant.now())
                .build());
        return toHistory(saved);
    }

    public List<NoteView> notesForAppointment(Long appointmentId, User actor) {
        Appointment appointment = requireAppointment(appointmentId);
        assertCanViewPatient(actor, appointment.getPatient());
        return notes.findByAppointmentIdOrderByCreatedAtDesc(appointmentId).stream().map(this::toNote).toList();
    }

    @Transactional
    public NoteView addNote(Long appointmentId, User actor, NoteCreateRequest request) {
        Appointment appointment = requireAppointment(appointmentId);
        if (actor.getRole() != Role.DOCTOR && actor.getRole() != Role.NURSE && actor.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only clinicians can add visit notes.");
        }
        VisitNote saved = notes.save(VisitNote.builder()
                .appointment(appointment)
                .author(actor)
                .body(request.body().trim())
                .createdAt(Instant.now())
                .build());
        return toNote(saved);
    }

    public List<PrescriptionView> prescriptionsForPatient(Long patientId, User actor) {
        PatientProfile patient = requirePatient(patientId);
        assertCanViewPatient(actor, patient);
        return prescriptions.findByPatientIdOrderByCreatedAtDesc(patientId).stream().map(this::toPrescription).toList();
    }

    public List<PrescriptionView> prescriptionsForAppointment(Long appointmentId, User actor) {
        Appointment appointment = requireAppointment(appointmentId);
        assertCanViewPatient(actor, appointment.getPatient());
        return prescriptions.findByAppointmentIdOrderByCreatedAtDesc(appointmentId).stream().map(this::toPrescription).toList();
    }

    @Transactional
    public PrescriptionView addPrescription(Long appointmentId, User actor, PrescriptionCreateRequest request) {
        if (actor.getRole() != Role.DOCTOR) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only doctors can write prescriptions.");
        }
        Appointment appointment = requireAppointment(appointmentId);
        var doctor = doctors.findByUserId(actor.getId())
                .orElseThrow(() -> new ApiException(HttpStatus.FORBIDDEN, "Doctor profile not found."));
        if (!appointment.getDoctor().getId().equals(doctor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only prescribe for your own visits.");
        }
        Prescription supersedes = null;
        if (request.supersedesId() != null) {
            supersedes = prescriptions.findById(request.supersedesId())
                    .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Prior prescription not found."));
        }
        Prescription saved = prescriptions.save(Prescription.builder()
                .appointment(appointment)
                .patient(appointment.getPatient())
                .doctor(doctor)
                .medication(request.medication().trim())
                .dosage(request.dosage().trim())
                .instructions(request.instructions().trim())
                .createdAt(Instant.now())
                .supersedes(supersedes)
                .build());
        return toPrescription(saved);
    }

    private PatientProfile requirePatient(Long patientId) {
        return patients.findById(patientId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Patient not found."));
    }

    private Appointment requireAppointment(Long appointmentId) {
        return appointments.findDetailedById(appointmentId)
                .orElseThrow(() -> new ApiException(HttpStatus.NOT_FOUND, "Appointment not found."));
    }

    private void assertClinician(User actor) {
        if (actor.getRole() != Role.DOCTOR && actor.getRole() != Role.NURSE && actor.getRole() != Role.ADMIN) {
            throw new ApiException(HttpStatus.FORBIDDEN, "Only clinic staff can access the patient directory.");
        }
    }

    private void assertCanViewPatient(User actor, PatientProfile patient) {
        if (actor.getRole() == Role.PATIENT && !patient.getUser().getId().equals(actor.getId())) {
            throw new ApiException(HttpStatus.FORBIDDEN, "You can only view your own records.");
        }
        if (actor.getRole() == Role.PATIENT) {
            return;
        }
        assertClinician(actor);
    }

    private PatientView toPatientView(PatientProfile patient) {
        User user = patient.getUser();
        return new PatientView(
                patient.getId(),
                user.getId(),
                user.fullName(),
                user.getEmail(),
                user.getPhone(),
                patient.getDateOfBirth(),
                patient.getBloodType(),
                patient.getEmergencyContactName(),
                patient.getEmergencyContactPhone(),
                patient.getInsuranceNumber()
        );
    }

    private HistoryView toHistory(MedicalHistoryEntry entry) {
        return new HistoryView(
                entry.getId(),
                entry.getTitle(),
                entry.getBody(),
                entry.getCreatedAt(),
                entry.getAuthor().fullName(),
                entry.getAuthor().getRole()
        );
    }

    private NoteView toNote(VisitNote note) {
        return new NoteView(
                note.getId(),
                note.getBody(),
                note.getCreatedAt(),
                note.getAuthor().fullName(),
                note.getAuthor().getRole()
        );
    }

    private PrescriptionView toPrescription(Prescription prescription) {
        return new PrescriptionView(
                prescription.getId(),
                prescription.getMedication(),
                prescription.getDosage(),
                prescription.getInstructions(),
                prescription.getCreatedAt(),
                prescription.getDoctor().getUser().fullName(),
                prescription.getSupersedes() == null ? null : prescription.getSupersedes().getId()
        );
    }
}
