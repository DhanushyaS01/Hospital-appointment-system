package com.clinicops.appointments.web;

import com.clinicops.appointments.domain.AppointmentSource;
import com.clinicops.appointments.domain.AppointmentStatus;
import com.clinicops.appointments.domain.Clinic;
import com.clinicops.appointments.repository.ClinicRepository;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.security.StaffUserDetails;
import com.clinicops.appointments.service.AppointmentService;
import com.clinicops.appointments.service.BusinessException;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.time.LocalDateTime;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.validation.BindingResult;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.ModelAttribute;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.servlet.mvc.support.RedirectAttributes;

@Controller
@RequestMapping("/reception")
public class ReceptionController {

    private final ClinicRepository clinicRepository;
    private final DoctorRepository doctorRepository;
    private final AppointmentService appointmentService;

    public ReceptionController(
            ClinicRepository clinicRepository,
            DoctorRepository doctorRepository,
            AppointmentService appointmentService) {
        this.clinicRepository = clinicRepository;
        this.doctorRepository = doctorRepository;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public String board(
            @AuthenticationPrincipal StaffUserDetails user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {
        LocalDate day = date == null ? LocalDate.now() : date;
        Clinic clinic = clinicRepository.findById(user.getClinicId())
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        model.addAttribute("clinic", clinic);
        model.addAttribute("date", day);
        model.addAttribute("appointments", appointmentService.clinicDayBoard(clinic.getId(), day));
        model.addAttribute("doctors", doctorRepository.findByClinicIdAndActiveTrueOrderByFullNameAsc(clinic.getId()));
        if (!model.containsAttribute("bookingForm")) {
            model.addAttribute("bookingForm", new BookingForm());
        }
        if (!model.containsAttribute("walkInForm")) {
            model.addAttribute("walkInForm", new BookingForm());
        }
        return "reception/board";
    }

    @PostMapping("/book")
    public String book(
            @AuthenticationPrincipal StaffUserDetails user,
            @Valid @ModelAttribute("bookingForm") BookingForm form,
            BindingResult bindingResult,
            RedirectAttributes ra) {
        Clinic clinic = clinicRepository.findById(user.getClinicId())
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        if (bindingResult.hasErrors()) {
            String details = bindingResult.getFieldErrors().stream()
                    .map(err -> err.getField() + ": " + err.getDefaultMessage())
                    .reduce((a, b) -> a + "; " + b)
                    .orElse("Please fill required booking fields");
            ra.addFlashAttribute("error", details);
            return "redirect:/reception";
        }
        try {
            appointmentService.book(
                    clinic,
                    form.getDoctorId(),
                    form.getStartAt(),
                    form.getPatientName(),
                    form.getPhone(),
                    form.getEmail(),
                    form.getReason(),
                    AppointmentSource.PHONE);
            ra.addFlashAttribute("success", "Appointment booked");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reception?date=" + form.getStartAt().toLocalDate();
    }

    @PostMapping("/walk-in")
    public String walkIn(
            @AuthenticationPrincipal StaffUserDetails user,
            @RequestParam Long doctorId,
            @RequestParam String patientName,
            @RequestParam String phone,
            @RequestParam(required = false) String reason,
            RedirectAttributes ra) {
        Clinic clinic = clinicRepository.findById(user.getClinicId())
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        try {
            var appt = appointmentService.walkIn(clinic, doctorId, patientName, phone, reason);
            ra.addFlashAttribute("success", "Walk-in checked in. Token #" + appt.getTokenNo());
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reception";
    }

    @PostMapping("/appointments/{id}/status")
    public String status(
            @PathVariable Long id,
            @RequestParam AppointmentStatus status,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            RedirectAttributes ra) {
        try {
            appointmentService.updateStatus(id, status);
            ra.addFlashAttribute("success", "Updated to " + status);
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/reception?date=" + (date == null ? LocalDate.now() : date);
    }
}
