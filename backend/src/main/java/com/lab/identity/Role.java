package com.lab.identity;

public enum Role {
    STUDENT("Student"),
    FACULTY("Faculty member"),
    LAB_ADMIN("Lab admin"),
    SYSTEM_ADMIN("System admin");

    private final String label;

    Role(String label) { this.label = label; }

    /** The name shown on pages. */
    public String getLabel() { return label; }
}
