package com.lab.identity;

import jakarta.persistence.*;

@Entity
@Table(name = "faculties")
public class Faculty {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String name;

    protected Faculty() {}

    public Long getId() { return id; }
    public String getName() { return name; }
}
