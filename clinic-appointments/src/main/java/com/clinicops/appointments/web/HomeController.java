package com.clinicops.appointments.web;

import com.clinicops.appointments.repository.ClinicRepository;
import com.clinicops.appointments.security.StaffUserDetails;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.stereotype.Controller;
import org.springframework.ui.Model;
import org.springframework.web.bind.annotation.GetMapping;

@Controller
public class HomeController {

    private final ClinicRepository clinicRepository;

    public HomeController(ClinicRepository clinicRepository) {
        this.clinicRepository = clinicRepository;
    }

    @GetMapping("/")
    public String home(Model model) {
        model.addAttribute("clinics", clinicRepository.findAll());
        return "public/home";
    }

    @GetMapping("/app")
    public String appHome(@AuthenticationPrincipal StaffUserDetails user) {
        if (user == null) {
            return "redirect:/login";
        }
        return switch (user.getRole()) {
            case ADMIN -> "redirect:/admin";
            case RECEPTION -> "redirect:/reception";
            case DOCTOR -> "redirect:/doctor";
        };
    }
}
