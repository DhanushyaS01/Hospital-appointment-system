package com.clinicops.appointments.service;

import com.clinicops.appointments.domain.AppointmentStatus;
import com.clinicops.appointments.repository.AppointmentRepository;
import java.time.LocalDate;
import java.util.LinkedHashMap;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReportService {

    private final AppointmentRepository appointmentRepository;

    public ReportService(AppointmentRepository appointmentRepository) {
        this.appointmentRepository = appointmentRepository;
    }

    @Transactional(readOnly = true)
    public Map<String, Object> dailySummary(Long clinicId, LocalDate date) {
        var from = date.atStartOfDay();
        var to = date.plusDays(1).atStartOfDay();
        long total = appointmentRepository.countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThan(
                clinicId, from, to);
        long completed = appointmentRepository.countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThanAndStatus(
                clinicId, from, to, AppointmentStatus.COMPLETED);
        long cancelled = appointmentRepository.countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThanAndStatus(
                clinicId, from, to, AppointmentStatus.CANCELLED);
        long noShow = appointmentRepository.countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThanAndStatus(
                clinicId, from, to, AppointmentStatus.NO_SHOW);
        long booked = appointmentRepository.countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThanAndStatus(
                clinicId, from, to, AppointmentStatus.BOOKED);

        Map<String, Object> summary = new LinkedHashMap<>();
        summary.put("date", date);
        summary.put("total", total);
        summary.put("booked", booked);
        summary.put("completed", completed);
        summary.put("cancelled", cancelled);
        summary.put("noShow", noShow);
        summary.put("noShowRate", total == 0 ? 0.0 : (noShow * 100.0 / total));
        return summary;
    }
}
