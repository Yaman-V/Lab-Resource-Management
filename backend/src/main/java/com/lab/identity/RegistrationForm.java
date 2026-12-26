package com.lab.identity;

/** The registration page's form. It asks only for the department; the faculty follows from it. */
public class RegistrationForm {
    private String fullName;
    private String email;
    private String password;
    private String universityId;
    private Long departmentId;
    private Role role;

    RegistrationRequest toRequest(Long facultyId) {
        return new RegistrationRequest(fullName, email, password, universityId, facultyId, departmentId, role);
    }

    public String getFullName() { return fullName; }
    public void setFullName(String fullName) { this.fullName = fullName; }
    public String getEmail() { return email; }
    public void setEmail(String email) { this.email = email; }
    public String getPassword() { return password; }
    public void setPassword(String password) { this.password = password; }
    public String getUniversityId() { return universityId; }
    public void setUniversityId(String universityId) { this.universityId = universityId; }
    public Long getDepartmentId() { return departmentId; }
    public void setDepartmentId(Long departmentId) { this.departmentId = departmentId; }
    public Role getRole() { return role; }
    public void setRole(Role role) { this.role = role; }
}
