package com.clinicops.appointments.config;

import com.clinicops.appointments.domain.Clinic;
import com.clinicops.appointments.domain.Department;
import com.clinicops.appointments.domain.Doctor;
import com.clinicops.appointments.domain.DoctorSchedule;
import com.clinicops.appointments.domain.Role;
import com.clinicops.appointments.domain.UserAccount;
import com.clinicops.appointments.repository.ClinicRepository;
import com.clinicops.appointments.repository.DepartmentRepository;
import com.clinicops.appointments.repository.DoctorRepository;
import com.clinicops.appointments.repository.DoctorScheduleRepository;
import com.clinicops.appointments.repository.UserAccountRepository;
import java.time.LocalTime;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.security.crypto.password.PasswordEncoder;

@Configuration
public class DemoDataLoader {

    @Bean
    CommandLineRunner seedDemoData(
            ClinicRepository clinicRepository,
            UserAccountRepository userAccountRepository,
            DepartmentRepository departmentRepository,
            DoctorRepository doctorRepository,
            DoctorScheduleRepository scheduleRepository,
            PasswordEncoder passwordEncoder) {
        return args -> {
            if (clinicRepository.count() > 0) {
                return;
            }

            Clinic clinic = new Clinic();
            clinic.setName("CareFirst Polyclinic");
            clinic.setSlug("carefirst");
            clinic.setPhone("+91-98765-00000");
            clinic.setAddress("12 MG Road, Bengaluru");
            clinic = clinicRepository.save(clinic);

            UserAccount admin = user("admin@carefirst.local", "Admin User", Role.ADMIN, clinic, passwordEncoder);
            UserAccount reception = user("reception@carefirst.local", "Front Desk", Role.RECEPTION, clinic, passwordEncoder);
            UserAccount doctorUser = user("dr.sharma@carefirst.local", "Dr. Ananya Sharma", Role.DOCTOR, clinic, passwordEncoder);
            userAccountRepository.save(admin);
            userAccountRepository.save(reception);
            doctorUser = userAccountRepository.save(doctorUser);

            Department general = dept(clinic, "General Medicine");
            Department dental = dept(clinic, "Dental");
            general = departmentRepository.save(general);
            dental = departmentRepository.save(dental);

            Doctor sharma = doctor(clinic, general, doctorUser, "Dr. Ananya Sharma", "General Physician", 20);
            Doctor mehta = doctor(clinic, dental, null, "Dr. Rohan Mehta", "Dentist", 30);
            sharma = doctorRepository.save(sharma);
            mehta = doctorRepository.save(mehta);

            for (int day = 1; day <= 5; day++) {
                scheduleRepository.save(schedule(sharma, day, LocalTime.of(9, 0), LocalTime.of(13, 0)));
                scheduleRepository.save(schedule(sharma, day, LocalTime.of(15, 0), LocalTime.of(18, 0)));
                scheduleRepository.save(schedule(mehta, day, LocalTime.of(10, 0), LocalTime.of(14, 0)));
            }
        };
    }

    private static UserAccount user(
            String email, String name, Role role, Clinic clinic, PasswordEncoder encoder) {
        UserAccount u = new UserAccount();
        u.setEmail(email);
        u.setFullName(name);
        u.setRole(role);
        u.setClinic(clinic);
        u.setPasswordHash(encoder.encode("password"));
        u.setActive(true);
        return u;
    }

    private static Department dept(Clinic clinic, String name) {
        Department d = new Department();
        d.setClinic(clinic);
        d.setName(name);
        d.setActive(true);
        return d;
    }

    private static Doctor doctor(
            Clinic clinic, Department department, UserAccount user, String name, String spec, int slot) {
        Doctor d = new Doctor();
        d.setClinic(clinic);
        d.setDepartment(department);
        d.setUser(user);
        d.setFullName(name);
        d.setSpecialization(spec);
        d.setSlotMinutes(slot);
        d.setActive(true);
        return d;
    }

    private static DoctorSchedule schedule(Doctor doctor, int day, LocalTime start, LocalTime end) {
        DoctorSchedule s = new DoctorSchedule();
        s.setDoctor(doctor);
        s.setDayOfWeek(day);
        s.setStartTime(start);
        s.setEndTime(end);
        return s;
    }
}
