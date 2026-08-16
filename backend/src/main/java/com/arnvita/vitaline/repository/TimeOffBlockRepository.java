package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.TimeOffBlock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.time.Instant;
import java.util.List;

public interface TimeOffBlockRepository extends JpaRepository<TimeOffBlock, Long> {
    List<TimeOffBlock> findByDoctorIdOrderByStartAtAsc(Long doctorId);

    @Query("""
            SELECT t FROM TimeOffBlock t
            WHERE t.doctor.id = :doctorId
              AND t.startAt < :endAt
              AND t.endAt > :startAt
            """)
    List<TimeOffBlock> findOverlapping(
            @Param("doctorId") Long doctorId,
            @Param("startAt") Instant startAt,
            @Param("endAt") Instant endAt
    );
}
