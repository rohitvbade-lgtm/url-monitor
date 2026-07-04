package com.mts.urlmonitor.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.PrePersist;
import jakarta.persistence.Table;
import java.time.Instant;
import lombok.AccessLevel;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

@Getter
@NoArgsConstructor(access = AccessLevel.PROTECTED)
@Entity
@Table(name = "health_checks")
public class HealthCheck {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "monitored_url_id", nullable = false)
    @Setter
    private MonitoredUrl monitoredUrl;

    @Column(name = "status_code")
    @Setter
    private Integer statusCode;

    @Column(name = "response_time_ms", nullable = false)
    @Setter
    private long responseTimeMs;

    @Column(name = "is_up", nullable = false)
    @Setter
    private boolean up;

    @Column(name = "error_message", length = 1024)
    @Setter
    private String errorMessage;

    @Column(name = "checked_at", nullable = false)
    @Setter
    private Instant checkedAt;

    public HealthCheck(
            MonitoredUrl monitoredUrl,
            Integer statusCode,
            long responseTimeMs,
            boolean up,
            String errorMessage,
            Instant checkedAt
    ) {
        this.monitoredUrl = monitoredUrl;
        this.statusCode = statusCode;
        this.responseTimeMs = responseTimeMs;
        this.up = up;
        this.errorMessage = errorMessage;
        this.checkedAt = checkedAt;
    }

    @PrePersist
    void prePersist() {
        if (checkedAt == null) {
            checkedAt = Instant.now();
        }
    }
}
