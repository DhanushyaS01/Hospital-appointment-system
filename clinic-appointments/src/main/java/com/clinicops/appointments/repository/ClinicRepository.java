package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.Clinic;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ClinicRepository extends JpaRepository<Clinic, Long> {
    Optional<Clinic> findBySlug(String slug);
}
