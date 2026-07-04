package com.mts.urlmonitor.dto;

import java.time.Instant;

public record LatestHealthCheckResponse(
        Integer statusCode,
        long responseTimeMs,
        boolean up,
        String errorMessage,
        Instant checkedAt
) {
}
