package com.mts.urlmonitor.service;

import com.mts.urlmonitor.config.MonitorProperties;
import java.io.IOException;
import java.net.ConnectException;
import java.net.URI;
import java.net.UnknownHostException;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.net.http.HttpTimeoutException;
import java.time.Clock;
import java.time.Duration;
import java.time.Instant;
import javax.net.ssl.SSLException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Component;

@RequiredArgsConstructor
@Component
public class UrlHealthChecker {

    private final HttpClient httpClient;
    private final Clock clock;
    private final MonitorProperties monitorProperties;

    public HealthCheckOutcome check(String url) {
        Instant startedAt = clock.instant();

        try {
            HttpRequest request = HttpRequest.newBuilder(URI.create(url))
                    .GET()
                    .timeout(monitorProperties.getReadTimeout())
                    .header("User-Agent", "url-monitor-mvp")
                    .build();

            HttpResponse<Void> response = httpClient.send(request, HttpResponse.BodyHandlers.discarding());
            long responseTimeMs = Duration.between(startedAt, clock.instant()).toMillis();
            int statusCode = response.statusCode();
            boolean up = statusCode >= 200 && statusCode < 400;
            String errorMessage = up ? null : "HTTP " + statusCode;
            return new HealthCheckOutcome(statusCode, responseTimeMs, up, errorMessage, clock.instant());
        } catch (IllegalArgumentException exception) {
            return failedOutcome(startedAt, "Invalid URL");
        } catch (HttpTimeoutException exception) {
            return failedOutcome(startedAt, "Request timed out");
        } catch (SSLException exception) {
            return failedOutcome(startedAt, "SSL error");
        } catch (ConnectException exception) {
            return failedOutcome(startedAt, "Connection failed");
        } catch (UnknownHostException exception) {
            return failedOutcome(startedAt, "Unable to resolve host");
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return failedOutcome(startedAt, "Request interrupted");
        } catch (IOException exception) {
            return failedOutcome(startedAt, "Network error: " + exception.getClass().getSimpleName());
        }
    }

    private HealthCheckOutcome failedOutcome(Instant startedAt, String errorMessage) {
        long responseTimeMs = Duration.between(startedAt, clock.instant()).toMillis();
        return new HealthCheckOutcome(null, responseTimeMs, false, errorMessage, clock.instant());
    }
}
