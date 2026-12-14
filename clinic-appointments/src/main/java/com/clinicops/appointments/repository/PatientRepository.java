package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.Patient;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface PatientRepository extends JpaRepository<Patient, Long> {
    Optional<Patient> findByClinicIdAndPhone(Long clinicId, String phone);
}
