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

    public Long getId() { return id; }
    public Long getFacultyId() { return facultyId; }
    public String getName() { return name; }
}
