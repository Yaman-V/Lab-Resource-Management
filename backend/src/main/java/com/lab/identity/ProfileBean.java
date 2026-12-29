package com.lab.identity;

import java.time.format.DateTimeFormatter;
import java.util.Locale;

/** The account details shown on the profile page. */
public class ProfileBean {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("d MMMM yyyy", Locale.ENGLISH);

    private final String fullName;
    private final String email;
    private final String universityId;
    private final Role role;
    private final String facultyName;
    private final String departmentName;
    private final String memberSince;

    ProfileBean(ProfileResponse profile) {
        this.fullName = profile.fullName();
        this.email = profile.email();
        this.universityId = profile.universityId();
        this.role = profile.role();
        this.facultyName = profile.facultyName();
        this.departmentName = profile.departmentName();
        this.memberSince = profile.createdAt().format(DATE);
    }

    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getUniversityId() { return universityId; }
    public Role getRole() { return role; }
    public String getFacultyName() { return facultyName; }
    public String getDepartmentName() { return departmentName; }
    public String getMemberSince() { return memberSince; }
}
