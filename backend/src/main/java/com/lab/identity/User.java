package com.lab.identity;

import jakarta.persistence.*;
import org.hibernate.annotations.DynamicUpdate;
import java.time.LocalDateTime;
import java.util.Locale;

/** Shared entity. Identity slice adds setters/fields as needed; others only read it. */
@Entity
@DynamicUpdate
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
    @Column(insertable = false, updatable = false)
    private LocalDateTime createdAt;

    protected User() {}

    User(String fullName, String email, String passwordHash, String universityId,
         Long facultyId, Long departmentId, Role role) {
        this.fullName = fullName;
        this.email = email;
        this.passwordHash = passwordHash;
        this.universityId = universityId;
        this.facultyId = facultyId;
        this.departmentId = departmentId;
        this.role = role;
        this.status = UserStatus.ACTIVE;
    }

    static String normalizeEmail(String email) {
        return email.trim().toLowerCase(Locale.ROOT);
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public String getPasswordHash() { return passwordHash; }
    void setPasswordHash(String passwordHash) { this.passwordHash = passwordHash; }
    public String getUniversityId() { return universityId; }
    public Long getFacultyId() { return facultyId; }
    public Long getDepartmentId() { return departmentId; }
    public Role getRole() { return role; }
    void setRole(Role role) { this.role = role; }
    public UserStatus getStatus() { return status; }
    void setStatus(UserStatus status) { this.status = status; }
    public boolean isDeleted() { return deleted; }
    void setDeleted(boolean deleted) { this.deleted = deleted; }
    public LocalDateTime getCreatedAt() { return createdAt; }
}
