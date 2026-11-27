package com.lab.identity;

import jakarta.persistence.*;
import java.time.LocalDateTime;

/** Shared entity. Identity slice adds setters/fields as needed; others only read it. */
@Entity
@Table(name = "users")
public class User {
    @Id @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    private String fullName;
    private String email;
    private String passwordHash;
    private String universityId;
    private Long facultyId;
    private Long departmentId;
    @Enumerated(EnumType.STRING) private Role role;
    @Enumerated(EnumType.STRING) private UserStatus status;
    private boolean deleted;
    private LocalDateTime createdAt;

    protected User() {}

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    public String getUniversityId() { return universityId; }
    public Long getFacultyId() { return facultyId; }
    public Long getDepartmentId() { return departmentId; }
    public Role getRole() { return role; }
    public UserStatus getStatus() { return status; }
    public boolean isDeleted() { return deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
