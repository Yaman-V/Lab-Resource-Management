package com.lab.identity;

import jakarta.persistence.*;

@Entity
@Table(name = "departments")
public class Department {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private Long facultyId;
    private String name;

    protected Department() {}

    Department(Long facultyId, String name) {
        this.facultyId = facultyId;
        this.name = name;
    }

    public Long getId() { return id; }
    public Long getFacultyId() { return facultyId; }
    public String getName() { return name; }
    void setName(String name) { this.name = name; }
}
