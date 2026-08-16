package com.arnvita.vitaline.config;

import com.arnvita.vitaline.domain.Appointment;
import com.arnvita.vitaline.domain.AppointmentStatus;
import com.arnvita.vitaline.domain.DoctorAvailability;
import com.arnvita.vitaline.domain.DoctorProfile;
import com.arnvita.vitaline.domain.MedicalHistoryEntry;
import com.arnvita.vitaline.domain.NurseProfile;
import com.arnvita.vitaline.domain.PatientProfile;
import com.arnvita.vitaline.domain.Prescription;
import com.arnvita.vitaline.domain.Role;
import com.arnvita.vitaline.domain.TimeOffBlock;
import com.arnvita.vitaline.domain.User;
import com.arnvita.vitaline.domain.VisitNote;
import com.arnvita.vitaline.repository.AppointmentRepository;
import com.arnvita.vitaline.repository.DoctorAvailabilityRepository;
import com.arnvita.vitaline.repository.DoctorProfileRepository;
import com.arnvita.vitaline.repository.MedicalHistoryEntryRepository;
import com.arnvita.vitaline.repository.NurseProfileRepository;
import com.arnvita.vitaline.repository.PatientProfileRepository;
import com.arnvita.vitaline.repository.PrescriptionRepository;
import com.arnvita.vitaline.repository.TimeOffBlockRepository;
import com.arnvita.vitaline.repository.UserRepository;
import com.arnvita.vitaline.repository.VisitNoteRepository;
import com.arnvita.vitaline.service.AppointmentService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.time.DayOfWeek;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalTime;
import java.time.ZoneId;
import java.time.temporal.TemporalAdjusters;

@Component
@Profile("!test")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);
    public static final String DEMO_PASSWORD = "ClinicDemo!23";

    private final UserRepository users;
    private final DoctorProfileRepository doctors;
    private final NurseProfileRepository nurses;
    private final PatientProfileRepository patients;
    private final DoctorAvailabilityRepository availability;
    private final TimeOffBlockRepository timeOff;
    private final AppointmentRepository appointments;
    private final MedicalHistoryEntryRepository history;
    private final VisitNoteRepository notes;
    private final PrescriptionRepository prescriptions;
    private final PasswordEncoder encoder;

    public DataSeeder(
            UserRepository users,
            DoctorProfileRepository doctors,
            NurseProfileRepository nurses,
            PatientProfileRepository patients,
            DoctorAvailabilityRepository availability,
            TimeOffBlockRepository timeOff,
            AppointmentRepository appointments,
            MedicalHistoryEntryRepository history,
            VisitNoteRepository notes,
            PrescriptionRepository prescriptions,
            PasswordEncoder encoder
    ) {
        this.users = users;
        this.doctors = doctors;
        this.nurses = nurses;
        this.patients = patients;
        this.availability = availability;
        this.timeOff = timeOff;
        this.appointments = appointments;
        this.history = history;
        this.notes = notes;
        this.prescriptions = prescriptions;
        this.encoder = encoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (users.count() > 0) {
            return;
        }
        String hash = encoder.encode(DEMO_PASSWORD);
        Instant now = Instant.now();

        User admin = user("ivan.p@example.net", hash, "Amara", "Okoye", "+1-212-555-0100", Role.ADMIN, now);
        User d1u = user("ivan.p@example.net", hash, "Elena", "Vasquez", "+1-212-555-0141", Role.DOCTOR, now);
        User d2u = user("frank.g@example.org", hash, "James", "Whitaker", "+1-212-555-0142", Role.DOCTOR, now);
        User d3u = user("frank.g@example.org", hash, "Priya", "Nair", "+1-212-555-0143", Role.DOCTOR, now);
        User n1u = user("iris.p@example.org", hash, "Sofia", "Chen", "+1-212-555-0161", Role.NURSE, now);
        User n2u = user("laura.c@example.net", hash, "Marcus", "Hill", "+1-212-555-0162", Role.NURSE, now);
        User p1u = user("carlos.r@example.net", hash, "Noah", "Bennett", "+1-917-555-0201", Role.PATIENT, now);
        User p2u = user("oscar.d@example.net", hash, "Aisha", "Rahman", "+1-917-555-0202", Role.PATIENT, now);
        User p3u = user("rachel.c@example.org", hash, "Owen", "Gallagher", "+1-917-555-0203", Role.PATIENT, now);
        User p4u = user("karen.d@example.net", hash, "Maya", "Santos", "+1-917-555-0204", Role.PATIENT, now);

        DoctorProfile cardio = doctors.save(DoctorProfile.builder()
                .user(d1u)
                .specialty("Cardiology")
                .bio("Heart-failure and preventive cardiology. 12 years at Vitaline.")
                .licenseNumber("NY-MD-48219")
                .build());
        DoctorProfile family = doctors.save(DoctorProfile.builder()
                .user(d2u)
                .specialty("Family Medicine")
                .bio("Primary care for adults and adolescents.")
                .licenseNumber("NY-MD-55102")
                .build());
        DoctorProfile peds = doctors.save(DoctorProfile.builder()
                .user(d3u)
                .specialty("Pediatrics")
                .bio("Well-child visits, asthma, and school physicals.")
                .licenseNumber("NY-MD-60344")
                .build());

        nurses.save(NurseProfile.builder().user(n1u).department("Cardiology suite").build());
        nurses.save(NurseProfile.builder().user(n2u).department("Primary care").build());

        weekdayHours(cardio);
        weekdayHours(family);
        weekdayHours(peds);

        PatientProfile noah = patients.save(PatientProfile.builder()
                .user(p1u)
                .dateOfBirth(LocalDate.of(1988, 4, 12))
                .bloodType("A+")
                .emergencyContactName("Lena Bennett")
                .emergencyContactPhone("917-555-2211")
                .insuranceNumber("VTL-100441")
                .build());
        PatientProfile aisha = patients.save(PatientProfile.builder()
                .user(p2u)
                .dateOfBirth(LocalDate.of(1994, 11, 3))
                .bloodType("O-")
                .emergencyContactName("Farid Rahman")
                .emergencyContactPhone("917-555-2288")
                .insuranceNumber("VTL-100892")
                .build());
        PatientProfile owen = patients.save(PatientProfile.builder()
                .user(p3u)
                .dateOfBirth(LocalDate.of(2016, 6, 21))
                .bloodType("B+")
                .emergencyContactName("Claire Gallagher")
                .emergencyContactPhone("917-555-2300")
                .insuranceNumber("VTL-101003")
                .build());
        PatientProfile maya = patients.save(PatientProfile.builder()
                .user(p4u)
                .dateOfBirth(LocalDate.of(1979, 1, 30))
                .bloodType("AB+")
                .emergencyContactName("Diego Santos")
                .emergencyContactPhone("917-555-2419")
                .insuranceNumber("VTL-101447")
                .build());

        ZoneId zone = AppointmentService.CLINIC_ZONE;
        LocalDate monday = LocalDate.now(zone).with(TemporalAdjusters.previousOrSame(DayOfWeek.MONDAY));

        timeOff.save(TimeOffBlock.builder()
                .doctor(peds)
                .startAt(at(monday.plusDays(4), 12, 0, zone))
                .endAt(at(monday.plusDays(4), 17, 0, zone))
                .reason("CME conference")
                .build());

        addHistory(noah, d1u, "Hypertension follow-up", "Diagnosed 2022. Home BP log averages 132/84. Continues lisinopril 10mg daily.");
        addHistory(noah, n1u, "Allergy list", "NKDA. Mild seasonal rhinitis in April–May.");
        addHistory(aisha, d2u, "Migraine pattern", "Photophobia with right-sided migraine 2–3 times per month. Responds to sumatriptan.");
        addHistory(owen, d3u, "Asthma action plan", "Mild persistent asthma. Fluticasone inhaler twice daily. Albuterol as rescue.");
        addHistory(maya, d1u, "Lipid panel trend", "LDL 148 mg/dL last draw. Discussed diet and possible statin at next visit.");

        Appointment noahCardio = appt(noah, cardio, at(monday, 9, 0, zone), statusFor(monday, 9, 0, zone), "Blood pressure review");
        Appointment aishaFamily = appt(aisha, family, at(monday, 10, 30, zone), statusFor(monday, 10, 30, zone), "Migraine follow-up");
        Appointment owenPeds = appt(owen, peds, at(monday.plusDays(1), 9, 0, zone), statusFor(monday.plusDays(1), 9, 0, zone), "Asthma check and school forms");
        appt(maya, cardio, at(monday.plusDays(1), 11, 0, zone), AppointmentStatus.NO_SHOW, "Cholesterol consult");
        appt(noah, family, at(monday.plusDays(2), 14, 0, zone), AppointmentStatus.CANCELLED, "Annual physical — patient rescheduled");
        Appointment mayaFamily = appt(maya, family, at(monday.plusDays(2), 9, 30, zone), statusFor(monday.plusDays(2), 9, 30, zone), "Fatigue and sleep");
        appt(aisha, cardio, at(monday.plusDays(3), 10, 0, zone), AppointmentStatus.SCHEDULED, "Palpitations workup");
        appt(owen, family, at(monday.plusDays(3), 15, 0, zone), AppointmentStatus.SCHEDULED, "Cold that is not resolving");
        appt(noah, cardio, at(monday.plusDays(4), 9, 30, zone), AppointmentStatus.SCHEDULED, "Medication refill visit");
        appt(maya, peds, at(monday.plusDays(4), 9, 0, zone), AppointmentStatus.SCHEDULED, "Bring grandson for vaccine catch-up");
        appt(aisha, family, at(monday.plusDays(4), 11, 0, zone), AppointmentStatus.SCHEDULED, "Refill discussion");

        LocalDate nextMonday = monday.plusWeeks(1);
        appt(noah, cardio, at(nextMonday, 10, 0, zone), AppointmentStatus.SCHEDULED, "Four-week blood pressure recheck");
        appt(aisha, family, at(nextMonday.plusDays(1), 9, 30, zone), AppointmentStatus.SCHEDULED, "Migraine diary review");
        appt(owen, peds, at(nextMonday.plusDays(2), 11, 0, zone), AppointmentStatus.SCHEDULED, "Well-child visit");
        appt(maya, family, at(nextMonday.plusDays(3), 14, 30, zone), AppointmentStatus.SCHEDULED, "Sleep follow-up");

        notes.save(VisitNote.builder()
                .appointment(noahCardio)
                .author(d1u)
                .body("BP 128/80 in clinic. Adherent to lisinopril. Encouraged DASH diet. Recheck in 4 weeks.")
                .createdAt(now)
                .build());
        notes.save(VisitNote.builder()
                .appointment(aishaFamily)
                .author(n2u)
                .body("Roomed. Pain 4/10. No fever. Aura described as shimmering light for 20 minutes.")
                .createdAt(now)
                .build());
        notes.save(VisitNote.builder()
                .appointment(owenPeds)
                .author(d3u)
                .body("Lungs clear today. Peak flow at personal best. School forms signed.")
                .createdAt(now)
                .build());

        prescriptions.save(Prescription.builder()
                .appointment(noahCardio)
                .patient(noah)
                .doctor(cardio)
                .medication("Lisinopril")
                .dosage("10 mg tablet")
                .instructions("Take one tablet by mouth every morning. Monitor for dizziness.")
                .createdAt(now)
                .build());
        prescriptions.save(Prescription.builder()
                .appointment(aishaFamily)
                .patient(aisha)
                .doctor(family)
                .medication("Sumatriptan")
                .dosage("50 mg tablet")
                .instructions("Take one tablet at onset of migraine. May repeat after 2 hours if needed. Max 200 mg/day.")
                .createdAt(now)
                .build());
        prescriptions.save(Prescription.builder()
                .appointment(mayaFamily)
                .patient(maya)
                .doctor(family)
                .medication("Melatonin")
                .dosage("3 mg")
                .instructions("Take 30 minutes before bedtime for two weeks, then follow up.")
                .createdAt(now)
                .build());

        log.info("Seeded Vitaline demo clinic. Shared password for all accounts: {}", DEMO_PASSWORD);
        log.info("Admin {} | Doctors {}, {}, {} | Nurses {}, {} | Patients {}, {}, {}, {}",
                admin.getEmail(), d1u.getEmail(), d2u.getEmail(), d3u.getEmail(),
                n1u.getEmail(), n2u.getEmail(), p1u.getEmail(), p2u.getEmail(), p3u.getEmail(), p4u.getEmail());
    }

    private User user(String email, String hash, String first, String last, String phone, Role role, Instant now) {
        return users.save(User.builder()
                .email(email)
                .passwordHash(hash)
                .firstName(first)
                .lastName(last)
                .phone(phone)
                .role(role)
                .enabled(true)
                .createdAt(now)
                .build());
    }

    private void weekdayHours(DoctorProfile doctor) {
        for (int day = 1; day <= 5; day++) {
            availability.save(DoctorAvailability.builder()
                    .doctor(doctor)
                    .dayOfWeek(day)
                    .startTime(LocalTime.of(9, 0))
                    .endTime(LocalTime.of(17, 0))
                    .build());
        }
    }

    private void addHistory(PatientProfile patient, User author, String title, String body) {
        history.save(MedicalHistoryEntry.builder()
                .patient(patient)
                .author(author)
                .title(title)
                .body(body)
                .createdAt(Instant.now())
                .build());
    }

    private Appointment appt(
            PatientProfile patient,
            DoctorProfile doctor,
            Instant start,
            AppointmentStatus status,
            String reason
    ) {
        return appointments.save(Appointment.builder()
                .patient(patient)
                .doctor(doctor)
                .startAt(start)
                .endAt(start.plusSeconds(30 * 60))
                .status(status)
                .reason(reason)
                .createdAt(Instant.now())
                .build());
    }

    private Instant at(LocalDate date, int hour, int minute, ZoneId zone) {
        return date.atTime(hour, minute).atZone(zone).toInstant();
    }

    private AppointmentStatus statusFor(LocalDate date, int hour, int minute, ZoneId zone) {
        Instant start = at(date, hour, minute, zone);
        return start.isBefore(Instant.now()) ? AppointmentStatus.COMPLETED : AppointmentStatus.SCHEDULED;
    }
}
