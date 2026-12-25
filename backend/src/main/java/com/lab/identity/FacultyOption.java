package com.lab.identity;

import java.util.List;

public record FacultyOption(Long id, String name, List<DepartmentOption> departments) {
    public record DepartmentOption(Long id, String name) {}
}
