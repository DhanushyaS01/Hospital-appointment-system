package com.clinicops.appointments.service;

import com.clinicops.appointments.domain.AppointmentStatus;
import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.domain.DoctorBlock;
import com.clinicops.appointments.domain.DoctorSchedule;
import com.clinicops.appointments.repository.AppointmentRepository;
import com.clinicops.appointments.repository.DoctorBlockRepository;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.repository.DoctorScheduleRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class SlotService {

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final DoctorBlockRepository blockRepository;
    private final AppointmentRepository appointmentRepository;

    public SlotService(
            DoctorRepository doctorRepository,
            DoctorScheduleRepository scheduleRepository,
            DoctorBlockRepository blockRepository,
            AppointmentRepository appointmentRepository) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.blockRepository = blockRepository;
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public List<LocalDateTime> availableSlots(Long doctorId, LocalDate date) {
        Doctor doctor = doctorRepository.findById(doctorId)
                .orElseThrow(() -> new BusinessException("Doctor not found"));
        if (!doctor.isActive()) {
            return List.of();
        }

        int isoDay = date.getDayOfWeek().getValue();
        List<DoctorSchedule> schedules = scheduleRepository.findByDoctorIdAndDayOfWeek(doctorId, isoDay);
        if (schedules.isEmpty()) {
            return List.of();
        }

        LocalDateTime dayStart = date.atStartOfDay();
        LocalDateTime dayEnd = date.plusDays(1).atStartOfDay();
        List<DoctorBlock> blocks = blockRepository.findOverlapping(doctorId, dayStart, dayEnd);
        Set<LocalDateTime> taken = new HashSet<>();
        for (LocalDateTime start : appointmentRepository.findTakenStarts(
                doctorId,
                dayStart,
                dayEnd,
                java.util.List.of(
                        AppointmentStatus.BOOKED,
                        AppointmentStatus.CHECKED_IN,
                        AppointmentStatus.IN_PROGRESS))) {
            taken.add(start.withSecond(0).withNano(0));
        }

        LocalDateTime now = LocalDateTime.now();
        List<LocalDateTime> slots = new ArrayList<>();
        int minutes = doctor.getSlotMinutes();

        for (DoctorSchedule schedule : schedules) {
            LocalDateTime cursor = LocalDateTime.of(date, schedule.getStartTime());
            LocalDateTime windowEnd = LocalDateTime.of(date, schedule.getEndTime());
            while (cursor.plusMinutes(minutes).compareTo(windowEnd) <= 0) {
                LocalDateTime slotStart = cursor.withSecond(0).withNano(0);
                LocalDateTime slotEnd = slotStart.plusMinutes(minutes);
                boolean blocked = false;
                for (DoctorBlock block : blocks) {
                    if (slotStart.isBefore(block.getEndAt()) && slotEnd.isAfter(block.getStartAt())) {
                        blocked = true;
                        break;
                    }
                }
                if (!blocked && !taken.contains(slotStart) && slotStart.isAfter(now)) {
                    slots.add(slotStart);
                }
                cursor = cursor.plusMinutes(minutes);
            }
        }
        return slots;
    }

    public LocalDateTime endOfSlot(Doctor doctor, LocalDateTime start) {
        return start.plusMinutes(doctor.getSlotMinutes());
    }

    public boolean isWithinSchedule(Doctor doctor, LocalDateTime start) {
        LocalDate date = start.toLocalDate();
        int isoDay = date.getDayOfWeek().getValue();
        LocalTime time = start.toLocalTime();
        LocalDateTime end = endOfSlot(doctor, start);
        List<DoctorSchedule> schedules = scheduleRepository.findByDoctorIdAndDayOfWeek(doctor.getId(), isoDay);
        boolean inWindow = schedules.stream().anyMatch(s ->
                !time.isBefore(s.getStartTime()) && !end.toLocalTime().isAfter(s.getEndTime()));
        if (!inWindow) {
            return false;
        }
        List<DoctorBlock> blocks = blockRepository.findOverlapping(
                doctor.getId(), date.atStartOfDay(), date.plusDays(1).atStartOfDay());
        return blocks.stream().noneMatch(b -> start.isBefore(b.getEndAt()) && end.isAfter(b.getStartAt()));
    }
}
