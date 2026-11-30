package com.lab.resources;

import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;

import java.util.List;
import java.util.Optional;

public interface ResourceRepository extends JpaRepository<Resource, Long>, JpaSpecificationExecutor<Resource> {
    Optional<Resource> findByIdAndDeletedFalse(Long id);

    List<Resource> findByDeletedFalse();

    List<Resource> findByDepartmentIdAndDeletedFalse(Long departmentId);
}
