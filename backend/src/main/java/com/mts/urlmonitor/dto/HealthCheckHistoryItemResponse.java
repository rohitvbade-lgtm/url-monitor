package com.mts.urlmonitor.dto;

import java.time.Instant;

public record HealthCheckHistoryItemResponse(
        Long id,
        Integer statusCode,
        long responseTimeMs,
        boolean up,
        String errorMessage,
        Instant checkedAt
) {
}
