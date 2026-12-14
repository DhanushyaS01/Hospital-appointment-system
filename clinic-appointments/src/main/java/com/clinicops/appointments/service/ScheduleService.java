package com.clinicops.appointments.service;

import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.domain.DoctorSchedule;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.repository.DoctorScheduleRepository;
import java.time.LocalTime;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ScheduleService {

    public static final Map<Integer, String> DAY_NAMES = Map.of(
            1, "Monday",
            2, "Tuesday",
            3, "Wednesday",
            4, "Thursday",
            5, "Friday",
            6, "Saturday",
            7, "Sunday");

    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;

    public ScheduleService(DoctorRepository doctorRepository, DoctorScheduleRepository scheduleRepository) {
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
    }

    @Transactional(readOnly = true)
    public Doctor requireClinicDoctor(Long clinicId, Long doctorId) {
        Doctor doctor = doctorRepository.findByIdWithDepartment(doctorId)
                .orElseThrow(() -> new BusinessException("Doctor not found"));
        if (!doctor.getClinic().getId().equals(clinicId)) {
            throw new BusinessException("Doctor does not belong to this clinic");
        }
        return doctor;
    }

    @Transactional(readOnly = true)
    public List<DoctorSchedule> listForDoctor(Long doctorId) {
        return scheduleRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId);
    }

    @Transactional
    public DoctorSchedule addWindow(Long clinicId, Long doctorId, int dayOfWeek, LocalTime start, LocalTime end) {
        if (dayOfWeek < 1 || dayOfWeek > 7) {
            throw new BusinessException("Day of week must be 1 (Mon) to 7 (Sun)");
        }
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("End time must be after start time");
        }
        Doctor doctor = requireClinicDoctor(clinicId, doctorId);
        DoctorSchedule schedule = new DoctorSchedule();
        schedule.setDoctor(doctor);
        schedule.setDayOfWeek(dayOfWeek);
        schedule.setStartTime(start);
        schedule.setEndTime(end);
        return scheduleRepository.save(schedule);
    }

    @Transactional
    public void deleteWindow(Long clinicId, Long scheduleId) {
        DoctorSchedule schedule = scheduleRepository.findById(scheduleId)
                .orElseThrow(() -> new BusinessException("Schedule window not found"));
        Long doctorId = schedule.getDoctor().getId();
        requireClinicDoctor(clinicId, doctorId);
        scheduleRepository.delete(schedule);
    }

    @Transactional
    public void replaceWeekdayHours(Long clinicId, Long doctorId, LocalTime start, LocalTime end, boolean includeWeekend) {
        if (start == null || end == null || !end.isAfter(start)) {
            throw new BusinessException("End time must be after start time");
        }
        Doctor doctor = requireClinicDoctor(clinicId, doctorId);
        List<DoctorSchedule> existing = scheduleRepository.findByDoctorIdOrderByDayOfWeekAscStartTimeAsc(doctorId);
        scheduleRepository.deleteAll(existing);

        int lastDay = includeWeekend ? 7 : 5;
        for (int day = 1; day <= lastDay; day++) {
            DoctorSchedule schedule = new DoctorSchedule();
            schedule.setDoctor(doctor);
            schedule.setDayOfWeek(day);
            schedule.setStartTime(start);
            schedule.setEndTime(end);
            scheduleRepository.save(schedule);
        }
    }

    @Transactional
    public void updateSlotMinutes(Long clinicId, Long doctorId, int slotMinutes) {
        if (slotMinutes < 5 || slotMinutes > 120) {
            throw new BusinessException("Slot minutes must be between 5 and 120");
        }
        Doctor doctor = requireClinicDoctor(clinicId, doctorId);
        doctor.setSlotMinutes(slotMinutes);
        doctorRepository.save(doctor);
    }

    public Map<Integer, String> dayNames() {
        Map<Integer, String> ordered = new LinkedHashMap<>();
        for (int day = 1; day <= 7; day++) {
            ordered.put(day, DAY_NAMES.get(day));
        }
        return ordered;
    }
}
