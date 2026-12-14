package com.clinicops.appointments.service;

import com.clinicops.appointments.domain.Appointment;
import com.clinicops.appointments.domain.AppointmentSource;
import com.clinicops.appointments.domain.AppointmentStatus;
import com.clinicops.appointments.domain.Clinic;
import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.domain.Patient;
import com.clinicops.appointments.repository.AppointmentRepository;
import com.clinicops.appointments.repository.DoctorRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AppointmentService {

    private final AppointmentRepository appointmentRepository;
    private final DoctorRepository doctorRepository;
    private final PatientService patientService;
    private final SlotService slotService;

    public AppointmentService(
            AppointmentRepository appointmentRepository,
            DoctorRepository doctorRepository,
            PatientService patientService,
            SlotService slotService) {
        this.appointmentRepository = appointmentRepository;
        this.doctorRepository = doctorRepository;
        this.patientService = patientService;
        this.slotService = slotService;
    }

    @Transactional(readOnly = true)
    public List<Appointment> clinicDayBoard(Long clinicId, LocalDate date) {
        return appointmentRepository.findClinicDayBoard(
                clinicId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }

    @Transactional(readOnly = true)
    public List<Appointment> doctorDay(Long doctorId, LocalDate date) {
        return appointmentRepository.findDoctorDay(
                doctorId, date.atStartOfDay(), date.plusDays(1).atStartOfDay());
    }

    @Transactional
    public Appointment book(
            Clinic clinic,
            Long doctorId,
            LocalDateTime startAt,
            String patientName,
            String phone,
            String email,
            String reason,
            AppointmentSource source) {

        Doctor doctor = doctorRepository.findByIdWithDepartment(doctorId)
                .orElseThrow(() -> new BusinessException("Doctor not found"));
        if (!doctor.getClinic().getId().equals(clinic.getId())) {
            throw new BusinessException("Doctor does not belong to this clinic");
        }
        if (!doctor.isActive()) {
            throw new BusinessException("Doctor is not accepting appointments");
        }
        if (!slotService.isWithinSchedule(doctor, startAt)) {
            throw new BusinessException("Selected time is outside doctor availability");
        }
        if (startAt.isBefore(LocalDateTime.now())) {
            throw new BusinessException("Cannot book a past slot");
        }

        Patient patient = patientService.findOrCreate(clinic, patientName, phone, email);
        Appointment appointment = new Appointment();
        appointment.setClinic(clinic);
        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
        appointment.setStartAt(startAt);
        appointment.setEndAt(slotService.endOfSlot(doctor, startAt));
        appointment.setStatus(AppointmentStatus.BOOKED);
        appointment.setSource(source);
        appointment.setReason(reason);

        try {
            return appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            throw new BusinessException("That slot was just taken. Please choose another time.");
        }
    }

    @Transactional
    public Appointment walkIn(
            Clinic clinic,
            Long doctorId,
            String patientName,
            String phone,
            String reason) {

        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessException("Doctor not found"));
        LocalDate today = LocalDate.now();
        LocalDateTime startAt = LocalDateTime.now()
                .withSecond(0)
                .withNano(0);
        // Align to next slot boundary for walk-ins using doctor's slot length
        int minutes = doctor.getSlotMinutes();
        int remainder = startAt.getMinute() % minutes;
        if (remainder != 0) {
            startAt = startAt.plusMinutes(minutes - remainder);
        }

        Patient patient = patientService.findOrCreate(clinic, patientName, phone, null);
        Integer maxToken = appointmentRepository.findMaxTokenForDay(
                clinic.getId(), today.atStartOfDay(), today.plusDays(1).atStartOfDay());
        int token = (maxToken == null ? 0 : maxToken) + 1;

        Appointment appointment = new Appointment();
        appointment.setClinic(clinic);
        appointment.setDoctor(doctor);
        appointment.setPatient(patient);
        appointment.setStartAt(startAt);
        appointment.setEndAt(slotService.endOfSlot(doctor, startAt));
        appointment.setStatus(AppointmentStatus.CHECKED_IN);
        appointment.setSource(AppointmentSource.WALK_IN);
        appointment.setReason(reason);
        appointment.setTokenNo(token);

        try {
            return appointmentRepository.saveAndFlush(appointment);
        } catch (DataIntegrityViolationException ex) {
            // nudge forward one slot if collision
            appointment.setStartAt(startAt.plusMinutes(minutes));
            appointment.setEndAt(slotService.endOfSlot(doctor, appointment.getStartAt()));
            return appointmentRepository.saveAndFlush(appointment);
        }
    }

    @Transactional
    public Appointment updateStatus(Long appointmentId, AppointmentStatus newStatus) {
        Appointment appointment = appointmentRepository.findById(appointmentId)
                .orElseThrow(() -> new BusinessException("Appointment not found"));
        AppointmentStatus current = appointment.getStatus();
        validateTransition(current, newStatus);
        appointment.setStatus(newStatus);
        if (newStatus == AppointmentStatus.CHECKED_IN && appointment.getTokenNo() == null) {
            LocalDate day = appointment.getStartAt().toLocalDate();
            Integer maxToken = appointmentRepository.findMaxTokenForDay(
                    appointment.getClinic().getId(),
                    day.atStartOfDay(),
                    day.plusDays(1).atStartOfDay());
            appointment.setTokenNo((maxToken == null ? 0 : maxToken) + 1);
        }
        return appointmentRepository.save(appointment);
    }

    @Transactional
    public Appointment cancel(Long appointmentId) {
        return updateStatus(appointmentId, AppointmentStatus.CANCELLED);
    }

    private void validateTransition(AppointmentStatus from, AppointmentStatus to) {
        if (from == to) {
            return;
        }
        boolean ok = switch (from) {
            case BOOKED -> to == AppointmentStatus.CHECKED_IN
                    || to == AppointmentStatus.CANCELLED
                    || to == AppointmentStatus.NO_SHOW
                    || to == AppointmentStatus.COMPLETED;
            case CHECKED_IN -> to == AppointmentStatus.IN_PROGRESS
                    || to == AppointmentStatus.COMPLETED
                    || to == AppointmentStatus.CANCELLED
                    || to == AppointmentStatus.NO_SHOW;
            case IN_PROGRESS -> to == AppointmentStatus.COMPLETED
                    || to == AppointmentStatus.CANCELLED;
            case COMPLETED, CANCELLED, NO_SHOW -> false;
        };
        if (!ok) {
            throw new BusinessException("Cannot change status from " + from + " to " + to);
        }
    }
}
