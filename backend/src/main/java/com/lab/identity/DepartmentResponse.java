package com.lab.identity;

public record DepartmentResponse(Long id, Long facultyId, String name) {
    static DepartmentResponse from(Department department) {
        return new DepartmentResponse(department.getId(), department.getFacultyId(), department.getName());
    }
}
