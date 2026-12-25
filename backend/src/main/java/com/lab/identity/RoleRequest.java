package com.lab.identity;

import jakarta.validation.constraints.NotNull;

public record RoleRequest(@NotNull Role role) {}
