package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.Doctor;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface DoctorRepository extends JpaRepository<Doctor, Long> {

    List<Doctor> findByClinicIdAndActiveTrueOrderByFullNameAsc(Long clinicId);

    List<Doctor> findByClinicIdAndDepartmentIdAndActiveTrueOrderByFullNameAsc(Long clinicId, Long departmentId);

    Optional<Doctor> findByUserId(Long userId);

    @Query("""
            select d from Doctor d
            join fetch d.department
            join fetch d.clinic
            where d.id = :id
            """)
    Optional<Doctor> findByIdWithDepartment(@Param("id") Long id);
}
