package com.lab.identity;

/** One row of the users page. */
public class UserBean {
    private final Long id;
    private final String fullName;
    private final String email;
    private final String universityId;
    private final Role role;
    private final UserStatus status;

    UserBean(UserSummaryResponse user) {
        this.id = user.id();
        this.fullName = user.fullName();
        this.email = user.email();
        this.universityId = user.universityId();
        this.role = user.role();
        this.status = user.status();
    }

    public Long getId() { return id; }
    public String getFullName() { return fullName; }
    public String getEmail() { return email; }
    public String getUniversityId() { return universityId; }
    public Role getRole() { return role; }
    public UserStatus getStatus() { return status; }
}
