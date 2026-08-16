package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.VisitNote;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface VisitNoteRepository extends JpaRepository<VisitNote, Long> {
    @Query("""
            SELECT n FROM VisitNote n JOIN FETCH n.author
            WHERE n.appointment.id = :appointmentId
            ORDER BY n.createdAt DESC
            """)
    List<VisitNote> findByAppointmentIdOrderByCreatedAtDesc(@Param("appointmentId") Long appointmentId);
}
