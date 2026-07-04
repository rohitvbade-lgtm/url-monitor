package com.mts.urlmonitor.service;

import com.mts.urlmonitor.dto.HealthCheckHistoryItemResponse;
import com.mts.urlmonitor.dto.MonitoredUrlResponse;
import com.mts.urlmonitor.exception.DuplicateActiveUrlException;
import com.mts.urlmonitor.exception.ResourceNotFoundException;
import com.mts.urlmonitor.mapper.MonitoredUrlMapper;
import com.mts.urlmonitor.model.HealthCheck;
import com.mts.urlmonitor.model.MonitoredUrl;
import com.mts.urlmonitor.repository.MonitoredUrlRepository;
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
    public List<HealthCheckHistoryItemResponse> getRecentHistory(Long id) {
        MonitoredUrl monitoredUrl = monitoredUrlRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Monitored URL not found: " + id));

        return healthCheckService.getRecentHistory(monitoredUrl.getId())
                .stream()
                .map(monitoredUrlMapper::toHistoryItem)
                .toList();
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
}
