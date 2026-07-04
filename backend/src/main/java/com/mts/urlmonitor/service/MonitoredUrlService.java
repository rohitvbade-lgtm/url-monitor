package com.mts.urlmonitor.service;

import com.mts.urlmonitor.dto.HealthCheckHistoryPageResponse;
import com.mts.urlmonitor.dto.MonitoredUrlResponse;
import com.mts.urlmonitor.exception.BadRequestException;
import com.mts.urlmonitor.exception.DuplicateActiveUrlException;
import com.mts.urlmonitor.exception.ResourceNotFoundException;
import com.mts.urlmonitor.mapper.MonitoredUrlMapper;
import com.mts.urlmonitor.model.HealthCheck;
import com.mts.urlmonitor.model.MonitoredUrl;
import com.mts.urlmonitor.repository.MonitoredUrlRepository;
import java.time.Instant;
import java.util.List;
import java.util.Map;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Slf4j
@RequiredArgsConstructor
@Service
public class MonitoredUrlService {

    private static final int HISTORY_PAGE_SIZE = 10;

    private final MonitoredUrlRepository monitoredUrlRepository;
    private final HealthCheckService healthCheckService;
    private final MonitoredUrlMapper monitoredUrlMapper;

    @Transactional
    public MonitoredUrlResponse registerAndCheckNow(String rawUrl) {
        String url = rawUrl.trim();
        if (monitoredUrlRepository.existsByUrlAndActiveTrue(url)) {
            throw new DuplicateActiveUrlException(url);
        }

        MonitoredUrl savedMonitoredUrl;
        try {
            savedMonitoredUrl = monitoredUrlRepository.saveAndFlush(new MonitoredUrl(url));
        } catch (DataIntegrityViolationException exception) {
            throw new DuplicateActiveUrlException(url);
        }

        HealthCheck latestHealthCheck = healthCheckService.performCheck(savedMonitoredUrl);
        log.info("Registered monitored URL {}", url);
        return monitoredUrlMapper.toResponse(savedMonitoredUrl, latestHealthCheck);
    }

    @Transactional(readOnly = true)
    public List<MonitoredUrlResponse> listActiveUrls() {
        List<MonitoredUrl> monitoredUrls = monitoredUrlRepository.findAllByActiveTrueOrderByCreatedAtDesc();
        Map<Long, HealthCheck> latestChecks = healthCheckService.getLatestChecks(
                monitoredUrls.stream().map(MonitoredUrl::getId).toList()
        );

        return monitoredUrls.stream()
                .map(monitoredUrl -> monitoredUrlMapper.toResponse(
                        monitoredUrl,
                        latestChecks.get(monitoredUrl.getId())
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public HealthCheckHistoryPageResponse getRecentHistory(Long id, String cursor) {
        MonitoredUrl monitoredUrl = monitoredUrlRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored URL not found: " + id));

        HistoryCursor historyCursor = parseCursor(cursor);

        List<HealthCheck> page = healthCheckService.getHistoryPage(
                monitoredUrl.getId(),
                historyCursor == null ? null : historyCursor.checkedAt(),
                historyCursor == null ? null : historyCursor.id(),
                HISTORY_PAGE_SIZE + 1
        );

        boolean hasMore = page.size() > HISTORY_PAGE_SIZE;
        List<HealthCheck> currentItems = hasMore ? page.subList(0, HISTORY_PAGE_SIZE) : page;
        String nextCursor = hasMore && !currentItems.isEmpty()
                ? toCursor(currentItems.get(currentItems.size() - 1))
                : null;

        return new HealthCheckHistoryPageResponse(currentItems.stream()
                .map(monitoredUrlMapper::toHistoryItem)
                .toList(), nextCursor);
    }

    @Transactional
    public void deactivate(Long id) {
        MonitoredUrl monitoredUrl = monitoredUrlRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored URL not found: " + id));

        monitoredUrl.setActive(false);
        monitoredUrlRepository.save(monitoredUrl);
        log.info("Deactivated monitored URL {}", monitoredUrl.getUrl());
    }

    @Transactional
    public MonitoredUrlResponse checkNow(Long id) {
        MonitoredUrl monitoredUrl = monitoredUrlRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored URL not found: " + id));

        HealthCheck latestHealthCheck = healthCheckService.performCheck(monitoredUrl);
        log.info("Manual check completed for {}", monitoredUrl.getUrl());
        return monitoredUrlMapper.toResponse(monitoredUrl, latestHealthCheck);
    }

    private HistoryCursor parseCursor(String cursor) {
        if (cursor == null || cursor.isBlank()) {
            return null;
        }

        String[] parts = cursor.split("\\|", 2);
        if (parts.length != 2) {
            throw new BadRequestException("cursor is invalid");
        }

        try {
            return new HistoryCursor(Instant.parse(parts[0]), Long.parseLong(parts[1]));
        } catch (RuntimeException exception) {
            throw new BadRequestException("cursor is invalid");
        }
    }

    private String toCursor(HealthCheck healthCheck) {
        return healthCheck.getCheckedAt() + "|" + healthCheck.getId();
    }

    private record HistoryCursor(Instant checkedAt, Long id) {
    }
}
