package com.clinicops.appointments.web;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.time.LocalDateTime;

public class BookingForm {

    @NotNull
    private Long doctorId;

    @NotNull(message = "Start time is required")
    private LocalDateTime startAt;

    @NotBlank(message = "Patient name is required")
    @Size(max = 120)
    private String patientName;

    @NotBlank(message = "Phone is required")
    @Pattern(regexp = "^[+0-9][0-9\\- ]{6,18}$", message = "Enter a valid phone number")
    private String phone;

    @Size(max = 120)
    private String email;

    @Size(max = 255)
    private String reason;

    public Long getDoctorId() {
        return doctorId;
    }

    public void setDoctorId(Long doctorId) {
        this.doctorId = doctorId;
    }

    public LocalDateTime getStartAt() {
        return startAt;
    }

    public void setStartAt(LocalDateTime startAt) {
        this.startAt = startAt;
    }

    public String getPatientName() {
        return patientName;
    }

    public void setPatientName(String patientName) {
        this.patientName = patientName;
    }

    public String getPhone() {
        return phone;
    }

    public void setPhone(String phone) {
        this.phone = phone;
    }

    public String getEmail() {
        return email;
    }

    public void setEmail(String email) {
        this.email = email;
    }

    public String getReason() {
        return reason;
    }

    public void setReason(String reason) {
        this.reason = reason;
    }
}
