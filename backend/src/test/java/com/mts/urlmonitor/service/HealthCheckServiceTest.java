package com.mts.urlmonitor.service;

import com.mts.urlmonitor.config.MonitorProperties;
import com.mts.urlmonitor.model.HealthCheck;
import com.mts.urlmonitor.repository.HealthCheckRepository;
import com.mts.urlmonitor.repository.MonitoredUrlRepository;
import java.time.Instant;
import java.util.List;
import java.util.concurrent.Executor;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Pageable;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class HealthCheckServiceTest {

    @Mock
    private MonitoredUrlRepository monitoredUrlRepository;

    @Mock
    private HealthCheckRepository healthCheckRepository;

    @Mock
    private UrlHealthChecker urlHealthChecker;

    @Mock
    private MonitorProperties monitorProperties;

    @Mock
    private Executor monitoringExecutor;

    private HealthCheckService healthCheckService;

    @BeforeEach
    void setUp() {
        healthCheckService = new HealthCheckService(
                monitoredUrlRepository,
                healthCheckRepository,
                urlHealthChecker,
                monitorProperties,
                monitoringExecutor
        );
    }

    @Test
    void shouldUseFirstPageQueryWhenCursorIsMissing() {
        when(healthCheckRepository.findByMonitoredUrlIdOrderByCheckedAtDescIdDesc(eq(7L), any(Pageable.class)))
                .thenReturn(List.of());

        List<HealthCheck> page = healthCheckService.getHistoryPage(7L, null, null, 11);

        assertThat(page).isEmpty();

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(healthCheckRepository).findByMonitoredUrlIdOrderByCheckedAtDescIdDesc(eq(7L), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(11);
        verify(healthCheckRepository, never()).findHistoryPageBeforeCursor(anyLong(), any(), any(), any(Pageable.class));
    }

    @Test
    void shouldUseCursorQueryWhenCursorIsProvided() {
        Instant cursorCheckedAt = Instant.parse("2026-07-05T12:00:00Z");
        when(healthCheckRepository.findHistoryPageBeforeCursor(eq(9L), eq(cursorCheckedAt), eq(99L), any(Pageable.class)))
                .thenReturn(List.of());

        List<HealthCheck> page = healthCheckService.getHistoryPage(9L, cursorCheckedAt, 99L, 11);

        assertThat(page).isEmpty();

        ArgumentCaptor<Pageable> pageableCaptor = ArgumentCaptor.forClass(Pageable.class);
        verify(healthCheckRepository).findHistoryPageBeforeCursor(eq(9L), eq(cursorCheckedAt), eq(99L), pageableCaptor.capture());
        assertThat(pageableCaptor.getValue().getPageNumber()).isZero();
        assertThat(pageableCaptor.getValue().getPageSize()).isEqualTo(11);
        verify(healthCheckRepository, never()).findByMonitoredUrlIdOrderByCheckedAtDescIdDesc(eq(9L), any(Pageable.class));
    }
}
