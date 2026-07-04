package com.mts.urlmonitor.dto;

import java.time.Instant;

public record MonitoredUrlResponse(
        Long id,
        String url,
        boolean active,
        Instant createdAt,
        LatestHealthCheckResponse latestHealthCheck
) {
}
