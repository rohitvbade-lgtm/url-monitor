package com.mts.urlmonitor.mapper;

import com.mts.urlmonitor.dto.HealthCheckHistoryItemResponse;
import com.mts.urlmonitor.dto.LatestHealthCheckResponse;
import com.mts.urlmonitor.dto.MonitoredUrlResponse;
import com.mts.urlmonitor.model.HealthCheck;
import com.mts.urlmonitor.model.MonitoredUrl;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

@Mapper(componentModel = "spring")
public interface MonitoredUrlMapper {

    @Mapping(target = "id", source = "monitoredUrl.id")
    @Mapping(target = "url", source = "monitoredUrl.url")
    @Mapping(target = "active", source = "monitoredUrl.active")
    @Mapping(target = "createdAt", source = "monitoredUrl.createdAt")
    @Mapping(target = "latestHealthCheck", source = "latestHealthCheck")
    MonitoredUrlResponse toResponse(MonitoredUrl monitoredUrl, HealthCheck latestHealthCheck);

    HealthCheckHistoryItemResponse toHistoryItem(HealthCheck healthCheck);

    LatestHealthCheckResponse toLatestHealthCheck(HealthCheck latestHealthCheck);
}
