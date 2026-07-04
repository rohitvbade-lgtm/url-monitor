package com.mts.urlmonitor.service;

import java.time.Instant;

public record HealthCheckOutcome(
        Integer statusCode,
        long responseTimeMs,
        boolean up,
        String errorMessage,
        Instant checkedAt
) {
}
