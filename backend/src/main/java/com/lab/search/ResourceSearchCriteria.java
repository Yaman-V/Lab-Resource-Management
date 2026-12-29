package com.lab.search;

import com.lab.resources.ResourceType;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;

/** Every field is optional; the filters that are given are combined with AND. */
public record ResourceSearchCriteria(
        @Size(max = 150) String name,
        ResourceType type,
        Long facultyId,
        Long departmentId,
        @Size(max = 200) String location,
        @Positive Integer minCapacity,
        @Size(max = 200) String specs) {
}
