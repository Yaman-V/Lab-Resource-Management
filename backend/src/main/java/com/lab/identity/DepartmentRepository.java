package com.lab.identity;

import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface DepartmentRepository extends JpaRepository<Department, Long> {
    List<Department> findAllByOrderByNameAsc();

    List<Department> findByFacultyIdOrderByNameAsc(Long facultyId);

    boolean existsByIdAndFacultyId(Long id, Long facultyId);
}
