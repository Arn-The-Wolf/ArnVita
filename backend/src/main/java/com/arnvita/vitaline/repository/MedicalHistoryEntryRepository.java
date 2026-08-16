package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.MedicalHistoryEntry;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;

public interface MedicalHistoryEntryRepository extends JpaRepository<MedicalHistoryEntry, Long> {
    @Query("""
            SELECT e FROM MedicalHistoryEntry e
            JOIN FETCH e.author
            WHERE e.patient.id = :patientId
            ORDER BY e.createdAt DESC
            """)
    List<MedicalHistoryEntry> findByPatientIdOrderByCreatedAtDesc(@Param("patientId") Long patientId);
}
