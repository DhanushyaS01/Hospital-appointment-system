package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.Appointment;
import com.clinicops.appointments.domain.AppointmentStatus;
import java.time.LocalDateTime;
import java.util.Collection;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AppointmentRepository extends JpaRepository<Appointment, Long> {

    @Query("""
            select a from Appointment a
            join fetch a.patient
            join fetch a.doctor d
            join fetch d.department
            where a.clinic.id = :clinicId
              and a.startAt >= :from
              and a.startAt < :to
            order by a.startAt asc, a.tokenNo asc
            """)
    List<Appointment> findClinicDayBoard(
            @Param("clinicId") Long clinicId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            select a from Appointment a
            join fetch a.patient
            where a.doctor.id = :doctorId
              and a.startAt >= :from
              and a.startAt < :to
            order by a.startAt asc
            """)
    List<Appointment> findDoctorDay(
            @Param("doctorId") Long doctorId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    @Query("""
            select a.startAt from Appointment a
            where a.doctor.id = :doctorId
              and a.startAt >= :from
              and a.startAt < :to
              and a.status in :statuses
            """)
    List<LocalDateTime> findTakenStarts(
            @Param("doctorId") Long doctorId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to,
            @Param("statuses") Collection<AppointmentStatus> statuses);

    @Query("""
            select coalesce(max(a.tokenNo), 0) from Appointment a
            where a.clinic.id = :clinicId
              and a.startAt >= :from
              and a.startAt < :to
            """)
    Integer findMaxTokenForDay(
            @Param("clinicId") Long clinicId,
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    long countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThanAndStatus(
            Long clinicId, LocalDateTime from, LocalDateTime to, AppointmentStatus status);

    long countByClinicIdAndStartAtGreaterThanEqualAndStartAtLessThan(
            Long clinicId, LocalDateTime from, LocalDateTime to);

    @Query("""
            select a from Appointment a
            join fetch a.patient
            join fetch a.doctor
            join fetch a.clinic
            where a.status = com.clinicops.appointments.domain.AppointmentStatus.BOOKED
              and a.startAt >= :from
              and a.startAt < :to
            """)
    List<Appointment> findBookedBetween(
            @Param("from") LocalDateTime from,
            @Param("to") LocalDateTime to);

    List<Appointment> findByPatientIdOrderByStartAtDesc(Long patientId);
}
