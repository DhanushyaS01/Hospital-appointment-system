package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.DoctorBlock;
import java.time.LocalDateTime;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DoctorBlockRepository extends JpaRepository<DoctorBlock, Long> {

    @Query("""
            select b from DoctorBlock b
            where b.doctor.id = :doctorId
              and b.startAt < :dayEnd
              and b.endAt > :dayStart
            """)
    List<DoctorBlock> findOverlapping(
            @Param("doctorId") Long doctorId,
            @Param("dayStart") LocalDateTime dayStart,
            @Param("dayEnd") LocalDateTime dayEnd);
}
