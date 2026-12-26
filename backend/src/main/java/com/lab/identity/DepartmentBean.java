package com.lab.identity;

/** A department as pages show it. */
public class DepartmentBean {
    private final Long id;
    private final String name;

    DepartmentBean(DepartmentResponse department) {
        this.id = department.id();
        this.name = department.name();
    }

    public Long getId() { return id; }
    public String getName() { return name; }
}
