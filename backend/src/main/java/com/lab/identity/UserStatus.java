package com.lab.identity;

public enum UserStatus {
    ACTIVE("Active"),
    BLOCKED("Blocked");

    private final String label;

    UserStatus(String label) { this.label = label; }

    /** The name shown on pages. */
    public String getLabel() { return label; }
}
