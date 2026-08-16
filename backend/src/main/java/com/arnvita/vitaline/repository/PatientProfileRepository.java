package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.PatientProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface PatientProfileRepository extends JpaRepository<PatientProfile, Long> {
    Optional<PatientProfile> findByUserId(Long userId);

    @Query("SELECT p FROM PatientProfile p JOIN FETCH p.user u ORDER BY u.lastName, u.firstName")
    List<PatientProfile> findAllWithUser();
}
