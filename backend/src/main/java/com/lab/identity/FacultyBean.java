package com.lab.identity;

import java.util.List;

/** A faculty with its departments, as pages show it. */
public class FacultyBean {
    private final Long id;
    private final String name;
    private final List<DepartmentBean> departments;

    private FacultyBean(FacultyResponse faculty) {
        this.id = faculty.id();
        this.name = faculty.name();
        this.departments = faculty.departments().stream().map(DepartmentBean::new).toList();
    }

    public static List<FacultyBean> listOf(List<FacultyResponse> faculties) {
        return faculties.stream().map(FacultyBean::new).toList();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
    public List<DepartmentBean> getDepartments() { return departments; }
}
