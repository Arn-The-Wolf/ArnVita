package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.Appointment;
import com.arnvita.vitaline.domain.AppointmentStatus;
import jakarta.persistence.LockModeType;
import jakarta.persistence.QueryHint;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.jpa.repository.QueryHints;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p JOIN FETCH p.user
            JOIN FETCH a.doctor d JOIN FETCH d.user
            WHERE a.id = :id
            """)
    Optional<Appointment> findDetailedById(@Param("id") Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @QueryHints(@QueryHint(name = "jakarta.persistence.lock.timeout", value = "4000"))
    @Query("""
            SELECT a FROM Appointment a
            WHERE a.doctor.id = :doctorId
              AND a.status <> com.arnvita.vitaline.domain.AppointmentStatus.CANCELLED
              AND a.startAt < :endAt
              AND a.endAt > :startAt
            """)
    List<Appointment> findOverlappingForUpdate(
            @Param("doctorId") Long doctorId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt
    );

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p JOIN FETCH p.user
            JOIN FETCH a.doctor d JOIN FETCH d.user
            WHERE a.doctor.id = :doctorId
              AND a.status <> com.arnvita.vitaline.domain.AppointmentStatus.CANCELLED
              AND a.startAt < :endAt
              AND a.endAt > :startAt
            ORDER BY a.startAt
            """)
    List<Appointment> findOverlapping(
            @Param("doctorId") Long doctorId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt
    );

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p JOIN FETCH p.user
            JOIN FETCH a.doctor d JOIN FETCH d.user
            WHERE a.patient.id = :patientId
            ORDER BY a.startAt DESC
            """)
    List<Appointment> findByPatientId(@Param("patientId") Long patientId);

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p JOIN FETCH p.user
            JOIN FETCH a.doctor d JOIN FETCH d.user
            WHERE a.doctor.id = :doctorId
              AND a.startAt >= :from
              AND a.startAt < :to
            ORDER BY a.startAt
            """)
    List<Appointment> findByDoctorAndRange(
            @Param("doctorId") Long doctorId,
            @Param("from") Instant from,
            @Param("to") Instant to
    );

    @Query("""
            SELECT a FROM Appointment a
            JOIN FETCH a.patient p JOIN FETCH p.user
            JOIN FETCH a.doctor d JOIN FETCH d.user
            WHERE a.startAt >= :from AND a.startAt < :to
            ORDER BY a.startAt
            """)
    List<Appointment> findInRange(@Param("from") Instant from, @Param("to") Instant to);

    long countByStartAtGreaterThanEqualAndStartAtLessThanAndStatus(
            Instant from, Instant to, AppointmentStatus status
    );

    long countByStartAtGreaterThanEqualAndStartAtLessThan(Instant from, Instant to);
}
