package com.lab.identity;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record NameRequest(@NotBlank @Size(max = 120) String name) {
    public NameRequest {
        name = name == null ? null : name.trim();
    }
}
