package com.clinicops.appointments.service;

import com.clinicops.appointments.domain.Appointment;
import com.clinicops.appointments.repository.AppointmentRepository;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.mail.SimpleMailMessage;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ReminderService {

    private static final Logger log = LoggerFactory.getLogger(ReminderService.class);

    private final AppointmentRepository appointmentRepository;
    private final JavaMailSender mailSender;
    private final boolean enabled;
    private final String fromAddress;

    public ReminderService(
            AppointmentRepository appointmentRepository,
            JavaMailSender mailSender,
            @Value("${app.reminder.enabled:false}") boolean enabled,
            @Value("${spring.mail.username:}") String fromAddress) {
        this.appointmentRepository = appointmentRepository;
        this.mailSender = mailSender;
        this.enabled = enabled;
        this.fromAddress = fromAddress == null || fromAddress.isBlank() ? "noreply@clinicops.local" : fromAddress;
    }

    @Scheduled(cron = "${app.reminder.cron:0 0 9 * * *}")
    @Transactional(readOnly = true)
    public void sendDayBeforeReminders() {
        if (!enabled) {
            return;
        }
        LocalDate target = LocalDate.now().plusDays(1);
        LocalDateTime from = target.atStartOfDay();
        LocalDateTime to = target.plusDays(1).atStartOfDay();
        List<Appointment> appointments = appointmentRepository.findBookedBetween(from, to);
        for (Appointment appointment : appointments) {
            String email = appointment.getPatient().getEmail();
            if (email == null || email.isBlank()) {
                continue;
            }
            try {
                SimpleMailMessage message = new SimpleMailMessage();
                message.setFrom(fromAddress);
                message.setTo(email);
                message.setSubject("Appointment reminder — " + appointment.getClinic().getName());
                message.setText("""
                        Hello %s,

                        Reminder: your appointment with %s is on %s.

                        Please arrive 10 minutes early. Reply to the clinic if you need to cancel.
                        """.formatted(
                        appointment.getPatient().getFullName(),
                        appointment.getDoctor().getFullName(),
                        appointment.getStartAt()));
                mailSender.send(message);
            } catch (Exception ex) {
                log.warn("Failed to send reminder for appointment {}: {}", appointment.getId(), ex.getMessage());
            }
        }
        log.info("Processed {} reminder candidates for {}", appointments.size(), target);
    }
}
