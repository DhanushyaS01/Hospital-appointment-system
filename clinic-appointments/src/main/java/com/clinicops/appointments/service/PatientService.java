package com.clinicops.appointments.service;

import com.clinicops.appointments.domain.Clinic;
import com.clinicops.appointments.domain.Patient;
import com.clinicops.appointments.repository.PatientRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PatientService {

    private final PatientRepository patientRepository;

    public PatientService(PatientRepository patientRepository) {
        this.patientRepository = patientRepository;
    }

    @Transactional
    public Patient findOrCreate(Clinic clinic, String fullName, String phone, String email) {
        String normalizedPhone = phone.trim();
        return patientRepository.findByClinicIdAndPhone(clinic.getId(), normalizedPhone)
                .map(existing -> {
                    existing.setFullName(fullName.trim());
                    if (email != null && !email.isBlank()) {
                        existing.setEmail(email.trim());
                    }
                    return existing;
                })
                .orElseGet(() -> {
                    Patient patient = new Patient();
                    patient.setClinic(clinic);
                    patient.setFullName(fullName.trim());
                    patient.setPhone(normalizedPhone);
                    if (email != null && !email.isBlank()) {
                        patient.setEmail(email.trim());
                    }
                    return patientRepository.save(patient);
                });
    }
}
