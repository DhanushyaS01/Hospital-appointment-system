package com.clinicops.appointments.web;

import com.clinicops.appointments.domain.AppointmentStatus;
import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.security.StaffUserDetails;
import com.clinicops.appointments.service.AppointmentService;
import com.clinicops.appointments.service.BusinessException;
import java.time.LocalDate;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/doctor")
public class DoctorController {

    private final DoctorRepository doctorRepository;
    private final AppointmentService appointmentService;

    public DoctorController(DoctorRepository doctorRepository, AppointmentService appointmentService) {
        this.doctorRepository = doctorRepository;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public String today(
            @AuthenticationPrincipal StaffUserDetails user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {
        Doctor doctor = doctorRepository.findByUserId(user.getId())
                .orElseThrow(() -> new BusinessException(
                        "No doctor profile linked to this login. Ask admin to link your account."));
        LocalDate day = date == null ? LocalDate.now() : date;
        model.addAttribute("doctor", doctor);
        model.addAttribute("date", day);
        model.addAttribute("appointments", appointmentService.doctorDay(doctor.getId(), day));
        return "doctor/today";
    }

    @PostMapping("/appointments/{id}/status")
    public String status(
            @PathVariable Long id,
            @RequestParam AppointmentStatus status,
            RedirectAttributes ra) {
        try {
            appointmentService.updateStatus(id, status);
            ra.addFlashAttribute("success", "Updated to " + status);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/doctor";
    }
}
