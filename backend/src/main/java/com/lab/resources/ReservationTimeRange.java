package com.lab.resources;

import java.time.LocalDateTime;

public record ReservationTimeRange(LocalDateTime startTime, LocalDateTime endTime, String status) {}
