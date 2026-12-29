package com.lab.search;

import com.lab.resources.ResourceType;
import jakarta.validation.constraints.AssertTrue;
import jakarta.validation.constraints.Positive;
import jakarta.validation.constraints.Size;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.LocalTime;
import org.springframework.format.annotation.DateTimeFormat;

/** Every field is optional; the filters that are given are combined with AND. */
public record ResourceSearchCriteria(
        @Size(max = 150) String name,
        ResourceType type,
        Long facultyId,
        Long departmentId,
        @Size(max = 200) String location,
        @Positive Integer minCapacity,
        @Size(max = 200) String specs,
        @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate date,
        @DateTimeFormat(pattern = "HH:mm") LocalTime from,
        @DateTimeFormat(pattern = "HH:mm") LocalTime to,
        Boolean availableNow,
        Boolean authorizedOnly) {

    @AssertTrue(message = "enter a date, a start time and a later end time, not in the past")
    boolean isPeriod() {
        if (date == null && from == null && to == null) {
            return true;
        }
        return date != null && from != null && to != null
                && to.isAfter(from) && !date.atTime(from).isBefore(LocalDateTime.now());
    }
}
