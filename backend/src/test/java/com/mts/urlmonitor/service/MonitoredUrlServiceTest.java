package com.mts.urlmonitor.service;

import com.mts.urlmonitor.dto.HealthCheckHistoryItemResponse;
import com.mts.urlmonitor.dto.HealthCheckHistoryPageResponse;
import com.mts.urlmonitor.exception.BadRequestException;
import com.mts.urlmonitor.mapper.MonitoredUrlMapper;
import com.mts.urlmonitor.model.HealthCheck;
import com.mts.urlmonitor.model.MonitoredUrl;
import com.mts.urlmonitor.repository.MonitoredUrlRepository;
import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class MonitoredUrlServiceTest {

    @Mock
    private MonitoredUrlRepository monitoredUrlRepository;

    @Mock
    private HealthCheckService healthCheckService;

    @Mock
    private MonitoredUrlMapper monitoredUrlMapper;

    private MonitoredUrlService monitoredUrlService;

    @BeforeEach
    void setUp() {
        monitoredUrlService = new MonitoredUrlService(
                monitoredUrlRepository,
                healthCheckService,
                monitoredUrlMapper
        );
    }

    @Test
    void shouldReturnFirstHistoryPageWithNextCursor() {
        stubHistoryItemMapping();
        MonitoredUrl monitoredUrl = monitoredUrl(7L);
        when(monitoredUrlRepository.findByIdAndActiveTrue(7L)).thenReturn(Optional.of(monitoredUrl));

        List<HealthCheck> healthChecks = IntStream.range(0, 11)
                .mapToObj(index -> healthCheck(
                        monitoredUrl,
                        200L - index,
                        Instant.parse("2026-07-05T10:00:00Z").minusSeconds(index)
                ))
                .toList();
        when(healthCheckService.getHistoryPage(7L, null, null, 11)).thenReturn(healthChecks);

        HealthCheckHistoryPageResponse response = monitoredUrlService.getRecentHistory(7L, null);

        assertThat(response.items()).hasSize(10);
        assertThat(response.items().get(0).id()).isEqualTo(200L);
        assertThat(response.nextCursor()).isEqualTo("2026-07-05T09:59:51Z|191");
        verify(healthCheckService).getHistoryPage(7L, null, null, 11);
    }

    @Test
    void shouldUseProvidedCursorAndFixedPageSize() {
        stubHistoryItemMapping();
        MonitoredUrl monitoredUrl = monitoredUrl(9L);
        when(monitoredUrlRepository.findByIdAndActiveTrue(9L)).thenReturn(Optional.of(monitoredUrl));

        Instant cursorTime = Instant.parse("2026-07-05T12:00:00Z");
        List<HealthCheck> healthChecks = List.of(
                healthCheck(monitoredUrl, 88L, cursorTime.minusSeconds(1)),
                healthCheck(monitoredUrl, 87L, cursorTime.minusSeconds(2))
        );
        when(healthCheckService.getHistoryPage(9L, cursorTime, 99L, 11)).thenReturn(healthChecks);

        HealthCheckHistoryPageResponse response =
                monitoredUrlService.getRecentHistory(9L, "2026-07-05T12:00:00Z|99");

        assertThat(response.items()).extracting(HealthCheckHistoryItemResponse::id)
                .containsExactly(88L, 87L);
        assertThat(response.nextCursor()).isNull();
        verify(healthCheckService).getHistoryPage(9L, cursorTime, 99L, 11);
    }

    @Test
    void shouldRejectInvalidCursor() {
        MonitoredUrl monitoredUrl = monitoredUrl(5L);
        when(monitoredUrlRepository.findByIdAndActiveTrue(5L)).thenReturn(Optional.of(monitoredUrl));

        assertThatThrownBy(() -> monitoredUrlService.getRecentHistory(5L, "bad-cursor"))
                .isInstanceOf(BadRequestException.class)
                .hasMessage("cursor is invalid");

        verify(healthCheckService, never()).getHistoryPage(any(), any(), any(), anyInt());
    }

    private MonitoredUrl monitoredUrl(Long id) {
        MonitoredUrl monitoredUrl = new MonitoredUrl("https://example.com");
        ReflectionTestUtils.setField(monitoredUrl, "id", id);
        return monitoredUrl;
    }

    private HealthCheck healthCheck(MonitoredUrl monitoredUrl, Long id, Instant checkedAt) {
        HealthCheck healthCheck = new HealthCheck(monitoredUrl, 200, 150, true, null, checkedAt);
        ReflectionTestUtils.setField(healthCheck, "id", id);
        return healthCheck;
    }

    private HealthCheckHistoryItemResponse toHistoryItem(HealthCheck healthCheck) {
        return new HealthCheckHistoryItemResponse(
                healthCheck.getId(),
                healthCheck.getStatusCode(),
                healthCheck.getResponseTimeMs(),
                healthCheck.isUp(),
                healthCheck.getErrorMessage(),
                healthCheck.getCheckedAt()
        );
    }

    private void stubHistoryItemMapping() {
        when(monitoredUrlMapper.toHistoryItem(any(HealthCheck.class)))
                .thenAnswer(invocation -> toHistoryItem(invocation.getArgument(0)));
    }
}
