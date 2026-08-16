package com.arnvita.vitaline.repository;

import com.arnvita.vitaline.domain.DoctorProfile;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface DoctorProfileRepository extends JpaRepository<DoctorProfile, Long> {
    Optional<DoctorProfile> findByUserId(Long userId);

    @Query("SELECT d FROM DoctorProfile d JOIN FETCH d.user u WHERE u.enabled = true")
    List<DoctorProfile> findAllEnabled();
}
