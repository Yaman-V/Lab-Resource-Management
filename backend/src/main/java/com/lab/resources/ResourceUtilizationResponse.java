package com.lab.resources;

import java.math.BigDecimal;
import java.util.Map;

public record ResourceUtilizationResponse(
        Long resourceId,
        long bookedMinutes,
        long schedulableMinutes,
        BigDecimal utilizationPercent,
        Map<String, Long> statusCounts) {}
