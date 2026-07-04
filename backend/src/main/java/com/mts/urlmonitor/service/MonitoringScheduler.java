package com.mts.urlmonitor.service;

import lombok.RequiredArgsConstructor;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class MonitoringScheduler {

    private final HealthCheckService healthCheckService;

    @Scheduled(
            initialDelayString = "${app.monitor.schedule.initial-delay:PT5S}",
            fixedDelayString = "${app.monitor.schedule.fixed-delay:PT60S}"
    )
    public void executeChecks() {
        healthCheckService.runScheduledChecks();
    }
}
