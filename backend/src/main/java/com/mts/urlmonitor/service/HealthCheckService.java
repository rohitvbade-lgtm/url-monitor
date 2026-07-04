package com.mts.urlmonitor.service;

import com.mts.urlmonitor.config.MonitorProperties;
import com.mts.urlmonitor.exception.ResourceNotFoundException;
import com.mts.urlmonitor.model.HealthCheck;
import com.mts.urlmonitor.model.MonitoredUrl;
import com.mts.urlmonitor.repository.HealthCheckRepository;
import com.mts.urlmonitor.repository.MonitoredUrlRepository;
import java.util.Collection;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.Executor;
import java.util.function.Function;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.data.domain.PageRequest;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@Service
public class HealthCheckService {

    private final MonitoredUrlRepository monitoredUrlRepository;
    private final HealthCheckRepository healthCheckRepository;
    private final UrlHealthChecker urlHealthChecker;
    private final MonitorProperties monitorProperties;
    private final Executor monitoringExecutor;

    public HealthCheckService(
            MonitoredUrlRepository monitoredUrlRepository,
            HealthCheckRepository healthCheckRepository,
            UrlHealthChecker urlHealthChecker,
            MonitorProperties monitorProperties,
            @Qualifier("monitoringExecutor") Executor monitoringExecutor
    ) {
        this.monitoredUrlRepository = monitoredUrlRepository;
        this.healthCheckRepository = healthCheckRepository;
        this.urlHealthChecker = urlHealthChecker;
        this.monitorProperties = monitorProperties;
        this.monitoringExecutor = monitoringExecutor;
    }

    public HealthCheck performCheck(MonitoredUrl monitoredUrl) {
        HealthCheckOutcome outcome = urlHealthChecker.check(monitoredUrl.getUrl());
        HealthCheck healthCheck = new HealthCheck(
                monitoredUrl,
                outcome.statusCode(),
                outcome.responseTimeMs(),
                outcome.up(),
                outcome.errorMessage(),
                outcome.checkedAt()
        );
        return healthCheckRepository.save(healthCheck);
    }

    public HealthCheck performCheckNow(Long id) {
        MonitoredUrl monitoredUrl = monitoredUrlRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored URL not found: " + id));
        return performCheck(monitoredUrl);
    }

    public void runScheduledChecks() {
        List<MonitoredUrl> monitoredUrls = monitoredUrlRepository.findAllByActiveTrueOrderByCreatedAtDesc();
        if (monitoredUrls.isEmpty()) {
            return;
        }

        log.info("Running scheduled checks for {} active URLs", monitoredUrls.size());

        List<CompletableFuture<Void>> futures = monitoredUrls.stream()
                .map(monitoredUrl -> CompletableFuture.runAsync(() -> safelyCheck(monitoredUrl), monitoringExecutor))
                .toList();

        CompletableFuture.allOf(futures.toArray(CompletableFuture[]::new)).join();
        log.info("Scheduled checks completed");
    }

    @Transactional(readOnly = true)
    public Map<Long, HealthCheck> getLatestChecks(Collection<Long> monitoredUrlIds) {
        if (monitoredUrlIds.isEmpty()) {
            return Map.of();
        }

        return healthCheckRepository.findLatestForMonitoredUrlIds(monitoredUrlIds)
                .stream()
                .collect(Collectors.toMap(
                        healthCheck -> healthCheck.getMonitoredUrl().getId(),
                        Function.identity(),
                        (left, right) -> left.getId() > right.getId() ? left : right
                ));
    }

    @Transactional(readOnly = true)
    public List<HealthCheck> getHistoryPage(
            Long monitoredUrlId,
            Instant cursorCheckedAt,
            Long cursorId,
            int limit
    ) {
        PageRequest pageRequest = PageRequest.of(0, limit);
        if (cursorCheckedAt == null || cursorId == null) {
            return healthCheckRepository.findByMonitoredUrlIdOrderByCheckedAtDescIdDesc(monitoredUrlId, pageRequest);
        }

        return healthCheckRepository.findHistoryPageBeforeCursor(
                monitoredUrlId,
                cursorCheckedAt,
                cursorId,
                pageRequest
        );
    }

    private void safelyCheck(MonitoredUrl monitoredUrl) {
        try {
            performCheck(monitoredUrl);
        } catch (Exception exception) {
            log.error("Failed to persist check for URL {}", monitoredUrl.getUrl(), exception);
        }
    }
}
