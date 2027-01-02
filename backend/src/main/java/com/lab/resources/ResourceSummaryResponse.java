package com.lab.resources;

import java.time.LocalTime;

public record ResourceSummaryResponse(
        Long id,
        ResourceType type,
        String name,
        String description,
        Long departmentId,
        String departmentName,
        String location,
        Integer capacity,
        ResourceStatus status,
        LocalTime openTime,
        LocalTime closeTime,
        String imageUrl,
        String categoryName) {
}
