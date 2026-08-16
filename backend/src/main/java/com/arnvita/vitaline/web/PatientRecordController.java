package com.arnvita.vitaline.web;

import com.arnvita.vitaline.dto.ApiDtos.HistoryCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.HistoryView;
import com.arnvita.vitaline.dto.ApiDtos.NoteCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.NoteView;
import com.arnvita.vitaline.dto.ApiDtos.PatientView;
import com.arnvita.vitaline.dto.ApiDtos.PrescriptionCreateRequest;
import com.arnvita.vitaline.dto.ApiDtos.PrescriptionView;
import com.arnvita.vitaline.security.CurrentUser;
import com.arnvita.vitaline.service.PatientRecordService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@Tag(name = "Patient records")
public class PatientRecordController {

    private final PatientRecordService records;

    public PatientRecordController(PatientRecordService records) {
        this.records = records;
    }

    @GetMapping("/api/patients")
    public List<PatientView> patients() {
        return records.listPatients(CurrentUser.require());
    }

    @GetMapping("/api/patients/{patientId}")
    public PatientView patient(@PathVariable Long patientId) {
        return records.getPatient(patientId, CurrentUser.require());
    }

    @GetMapping("/api/patients/{patientId}/history")
    @Operation(summary = "Append-only medical history for a patient")
    public List<HistoryView> history(@PathVariable Long patientId) {
        return records.history(patientId, CurrentUser.require());
    }

    @PostMapping("/api/patients/{patientId}/history")
    @ResponseStatus(HttpStatus.CREATED)
    public HistoryView addHistory(@PathVariable Long patientId, @Valid @RequestBody HistoryCreateRequest request) {
        return records.addHistory(patientId, CurrentUser.require(), request);
    }

    @GetMapping("/api/patients/{patientId}/prescriptions")
    public List<PrescriptionView> patientPrescriptions(@PathVariable Long patientId) {
        return records.prescriptionsForPatient(patientId, CurrentUser.require());
    }

    @GetMapping("/api/appointments/{appointmentId}/notes")
    public List<NoteView> notes(@PathVariable Long appointmentId) {
        return records.notesForAppointment(appointmentId, CurrentUser.require());
    }

    @PostMapping("/api/appointments/{appointmentId}/notes")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Add a timestamped visit note. Existing notes are never overwritten.")
    public NoteView addNote(@PathVariable Long appointmentId, @Valid @RequestBody NoteCreateRequest request) {
        return records.addNote(appointmentId, CurrentUser.require(), request);
    }

    @GetMapping("/api/appointments/{appointmentId}/prescriptions")
    public List<PrescriptionView> appointmentPrescriptions(@PathVariable Long appointmentId) {
        return records.prescriptionsForAppointment(appointmentId, CurrentUser.require());
    }

    @PostMapping("/api/appointments/{appointmentId}/prescriptions")
    @ResponseStatus(HttpStatus.CREATED)
    @Operation(summary = "Write a new prescription version. Prior versions remain in the chart.")
    public PrescriptionView addPrescription(
            @PathVariable Long appointmentId,
            @Valid @RequestBody PrescriptionCreateRequest request
    ) {
        return records.addPrescription(appointmentId, CurrentUser.require(), request);
    }
}
