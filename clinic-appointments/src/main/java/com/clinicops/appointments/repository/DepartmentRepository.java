package com.clinicops.appointments.repository;

import com.clinicops.appointments.domain.Department;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findByClinicIdAndActiveTrueOrderByNameAsc(Long clinicId);
}
