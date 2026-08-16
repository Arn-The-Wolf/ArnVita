package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.Prescription;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface PrescriptionRepository extends JpaRepository<Prescription, Long> {
    @Query("""
            SELECT p FROM Prescription p
            JOIN FETCH p.doctor d JOIN FETCH d.user
            WHERE p.patient.id = :patientId
            ORDER BY p.createdAt DESC
            """)
    List<Prescription> findByPatientIdOrderByCreatedAtDesc(@Param("patientId") Long patientId);

    @Query("""
            SELECT p FROM Prescription p
            JOIN FETCH p.doctor d JOIN FETCH d.user
            WHERE p.appointment.id = :appointmentId
            ORDER BY p.createdAt DESC
            """)
    List<Prescription> findByAppointmentIdOrderByCreatedAtDesc(@Param("appointmentId") Long appointmentId);
}
