package com.clinicops.appointments.web;

import com.clinicops.appointments.domain.Clinic;
import com.clinicops.appointments.domain.Department;
import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.domain.DoctorSchedule;
import com.clinicops.appointments.repository.ClinicRepository;
import com.clinicops.appointments.repository.DepartmentRepository;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.repository.DoctorScheduleRepository;
import com.clinicops.appointments.security.StaffUserDetails;
import com.clinicops.appointments.service.BusinessException;
import com.clinicops.appointments.service.ReportService;
import com.clinicops.appointments.service.ScheduleService;
import java.time.LocalDate;
import java.time.LocalTime;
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
@RequestMapping("/admin")
public class AdminController {

    private final ClinicRepository clinicRepository;
    private final DepartmentRepository departmentRepository;
    private final DoctorRepository doctorRepository;
    private final DoctorScheduleRepository scheduleRepository;
    private final ReportService reportService;
    private final ScheduleService scheduleService;

    public AdminController(
            ClinicRepository clinicRepository,
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            DoctorScheduleRepository scheduleRepository,
            ReportService reportService,
            ScheduleService scheduleService) {
        this.clinicRepository = clinicRepository;
        this.departmentRepository = departmentRepository;
        this.doctorRepository = doctorRepository;
        this.scheduleRepository = scheduleRepository;
        this.reportService = reportService;
        this.scheduleService = scheduleService;
    }

    @GetMapping
    public String dashboard(
            @AuthenticationPrincipal StaffUserDetails user,
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
            Model model) {
        Clinic clinic = clinicRepository.findById(user.getClinicId())
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        LocalDate day = date == null ? LocalDate.now() : date;
        model.addAttribute("clinic", clinic);
        model.addAttribute("date", day);
        model.addAttribute("summary", reportService.dailySummary(clinic.getId(), day));
        model.addAttribute("departments", departmentRepository.findByClinicIdAndActiveTrueOrderByNameAsc(clinic.getId()));
        model.addAttribute("doctors", doctorRepository.findByClinicIdAndActiveTrueOrderByFullNameAsc(clinic.getId()));
        model.addAttribute("bookingLink", "/book/" + clinic.getSlug());
        return "admin/dashboard";
    }

    @PostMapping("/departments")
    public String addDepartment(
            @AuthenticationPrincipal StaffUserDetails user,
            @RequestParam String name,
            RedirectAttributes ra) {
        Clinic clinic = clinicRepository.findById(user.getClinicId())
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        Department department = new Department();
        department.setClinic(clinic);
        department.setName(name.trim());
        department.setActive(true);
        departmentRepository.save(department);
        ra.addFlashAttribute("success", "Department added");
        return "redirect:/admin";
    }

    @PostMapping("/doctors")
    public String addDoctor(
            @AuthenticationPrincipal StaffUserDetails user,
            @RequestParam String fullName,
            @RequestParam Long departmentId,
            @RequestParam(defaultValue = "20") int slotMinutes,
            @RequestParam(required = false) String specialization,
            RedirectAttributes ra) {
        Clinic clinic = clinicRepository.findById(user.getClinicId())
                .orElseThrow(() -> new BusinessException("Clinic not found"));
        Department department = departmentRepository.findById(departmentId)
                .orElseThrow(() -> new BusinessException("Department not found"));
        Doctor doctor = new Doctor();
        doctor.setClinic(clinic);
        doctor.setDepartment(department);
        doctor.setFullName(fullName.trim());
        doctor.setSpecialization(specialization);
        doctor.setSlotMinutes(slotMinutes);
        doctor.setActive(true);
        doctor = doctorRepository.save(doctor);

        for (int day = 1; day <= 5; day++) {
            DoctorSchedule schedule = new DoctorSchedule();
            schedule.setDoctor(doctor);
            schedule.setDayOfWeek(day);
            schedule.setStartTime(LocalTime.of(9, 0));
            schedule.setEndTime(LocalTime.of(13, 0));
            scheduleRepository.save(schedule);
        }
        ra.addFlashAttribute("success", "Doctor added with Mon–Fri 9am–1pm schedule");
        return "redirect:/admin/doctors/" + doctor.getId() + "/schedule";
    }

    @GetMapping("/doctors/{doctorId}/schedule")
    public String doctorSchedule(
            @AuthenticationPrincipal StaffUserDetails user,
            @PathVariable Long doctorId,
            Model model) {
        var doctor = scheduleService.requireClinicDoctor(user.getClinicId(), doctorId);
        model.addAttribute("doctor", doctor);
        model.addAttribute("schedules", scheduleService.listForDoctor(doctorId));
        model.addAttribute("dayNames", scheduleService.dayNames());
        return "admin/schedule";
    }

    @PostMapping("/doctors/{doctorId}/schedule")
    public String addScheduleWindow(
            @AuthenticationPrincipal StaffUserDetails user,
            @PathVariable Long doctorId,
            @RequestParam int dayOfWeek,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            RedirectAttributes ra) {
        try {
            scheduleService.addWindow(user.getClinicId(), doctorId, dayOfWeek, startTime, endTime);
            ra.addFlashAttribute("success", "Availability window added");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/doctors/" + doctorId + "/schedule";
    }

    @PostMapping("/doctors/{doctorId}/schedule/replace")
    public String replaceSchedule(
            @AuthenticationPrincipal StaffUserDetails user,
            @PathVariable Long doctorId,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime startTime,
            @RequestParam @DateTimeFormat(iso = DateTimeFormat.ISO.TIME) LocalTime endTime,
            @RequestParam(defaultValue = "false") boolean includeWeekend,
            RedirectAttributes ra) {
        try {
            scheduleService.replaceWeekdayHours(
                    user.getClinicId(), doctorId, startTime, endTime, includeWeekend);
            ra.addFlashAttribute("success", "Schedule replaced");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/doctors/" + doctorId + "/schedule";
    }

    @PostMapping("/doctors/{doctorId}/slot-minutes")
    public String updateSlotMinutes(
            @AuthenticationPrincipal StaffUserDetails user,
            @PathVariable Long doctorId,
            @RequestParam int slotMinutes,
            RedirectAttributes ra) {
        try {
            scheduleService.updateSlotMinutes(user.getClinicId(), doctorId, slotMinutes);
            ra.addFlashAttribute("success", "Slot length updated");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/doctors/" + doctorId + "/schedule";
    }

    @PostMapping("/schedules/{scheduleId}/delete")
    public String deleteSchedule(
            @AuthenticationPrincipal StaffUserDetails user,
            @PathVariable Long scheduleId,
            @RequestParam Long doctorId,
            RedirectAttributes ra) {
        try {
            scheduleService.deleteWindow(user.getClinicId(), scheduleId);
            ra.addFlashAttribute("success", "Availability window removed");
        } catch (BusinessException ex) {
            ra.addFlashAttribute("error", ex.getMessage());
        }
        return "redirect:/admin/doctors/" + doctorId + "/schedule";
    }
}
