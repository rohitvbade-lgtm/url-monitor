package com.mts.urlmonitor.dto;

import java.util.List;

public record HealthCheckHistoryPageResponse(
        List<HealthCheckHistoryItemResponse> items,
        String nextCursor
) {
}
