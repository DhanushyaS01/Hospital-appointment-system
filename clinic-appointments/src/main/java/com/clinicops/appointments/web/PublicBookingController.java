package com.clinicops.appointments.web;

import com.clinicops.appointments.domain.AppointmentSource;
import com.clinicops.appointments.domain.Clinic;
import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.repository.ClinicRepository;
import com.clinicops.appointments.repository.DepartmentRepository;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.service.AppointmentService;
import com.clinicops.appointments.service.BusinessException;
import com.clinicops.appointments.service.SlotService;
import jakarta.validation.Valid;
import java.time.LocalDate;
import java.util.List;
import org.springframework.format.annotation.DateTimeFormat;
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
@RequestMapping("/book/{slug}")
public class PublicBookingController {

    private final ClinicRepository clinicRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final SlotService slotService;
    private final AppointmentService appointmentService;

    public PublicBookingController(
            ClinicRepository clinicRepository,
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            SlotService slotService,
            AppointmentService appointmentService) {
        this.clinicRepository = clinicRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.slotService = slotService;
        this.appointmentService = appointmentService;
    }

    @GetMapping
    public String bookPage(
            @PathVariable String slug,
            @RequestParam(required = false) Long departmentId,
            @RequestParam(required = false) Long doctorId,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {

        Clinic clinic = clinicRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        LocalDate selectedDate = date == null ? LocalDate.now() : date;
        List<Doctor> doctors = departmentId == null
                ? doctorRepository.findByClinicIdAndActiveTrueOrderByFullNameAsc(clinic.getId())
                : doctorRepository.findByClinicIdAndDepartmentIdAndActiveTrueOrderByFullNameAsc(
                        clinic.getId(), departmentId);

        model.addAttribute("clinic", clinic);
        model.addAttribute("departments", departmentRepository.findByClinicIdAndActiveTrueOrderByNameAsc(clinic.getId()));
        model.addAttribute("doctors", doctors);
        model.addAttribute("departmentId", departmentId);
        model.addAttribute("doctorId", doctorId);
        model.addAttribute("date", selectedDate);
        model.addAttribute("slots", doctorId == null
                ? List.of()
                : slotService.availableSlots(doctorId, selectedDate));
        if (!model.containsAttribute("bookingForm")) {
            BookingForm form = new BookingForm();
            form.setDoctorId(doctorId);
            model.addAttribute("bookingForm", form);
        }
        return "public/book";
    }

    @PostMapping
    public String submit(
            @PathVariable String slug,
            @Valid @ModelAttribute("bookingForm") BookingForm form,
            BindingResult bindingResult,
            RedirectAttributes redirectAttributes,
            Model model) {

        Clinic clinic = clinicRepository.findBySlug(slug)
                .orElseThrow(() -> new BusinessException("Clinic not found"));

        if (bindingResult.hasErrors()) {
            return bookPage(slug, null, form.getDoctorId(),
                    form.getStartAt() == null ? LocalDate.now() : form.getStartAt().toLocalDate(), model);
        }

        try {
            var appointment = appointmentService.book(
                    clinic,
                    form.getDoctorId(),
                    form.getStartAt(),
                    form.getPatientName(),
                    form.getPhone(),
                    form.getEmail(),
                    form.getReason(),
                    AppointmentSource.ONLINE);
            redirectAttributes.addFlashAttribute("success",
                    "Booked! Confirmation #" + appointment.getId() + " at " + appointment.getStartAt());
            return "redirect:/book/" + slug;
        } catch (BusinessException ex) {
            redirectAttributes.addFlashAttribute("error", ex.getMessage());
            redirectAttributes.addFlashAttribute("bookingForm", form);
            return "redirect:/book/" + slug + "?doctorId=" + form.getDoctorId()
                    + "&date=" + form.getStartAt().toLocalDate();
        }
    }
}
