package com.mts.urlmonitor.service;

import com.mts.urlmonitor.config.MonitorProperties;
import com.sun.net.httpserver.HttpExchange;
import com.sun.net.httpserver.HttpHandler;
import com.sun.net.httpserver.HttpServer;
import java.io.IOException;
import java.net.InetSocketAddress;
import java.net.http.HttpClient;
import java.time.Clock;
import java.time.Duration;
import java.util.concurrent.Executors;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class UrlHealthCheckerTest {

    private HttpServer httpServer;

    @AfterEach
    void tearDown() {
        if (httpServer != null) {
            httpServer.stop(0);
        }
    }

    @Test
    void shouldMarkSuccessfulResponseAsUp() throws Exception {
        startServer(exchange -> respond(exchange, 204));
        UrlHealthChecker checker = createChecker(Duration.ofSeconds(2));

        HealthCheckOutcome outcome = checker.check("http://127.0.0.1:" + httpServer.getAddress().getPort() + "/health");

        assertThat(outcome.up()).isTrue();
        assertThat(outcome.statusCode()).isEqualTo(204);
        assertThat(outcome.errorMessage()).isNull();
    }

    @Test
    void shouldMarkServerErrorsAsDown() throws Exception {
        startServer(exchange -> respond(exchange, 503));
        UrlHealthChecker checker = createChecker(Duration.ofSeconds(2));

        HealthCheckOutcome outcome = checker.check("http://127.0.0.1:" + httpServer.getAddress().getPort() + "/health");

        assertThat(outcome.up()).isFalse();
        assertThat(outcome.statusCode()).isEqualTo(503);
        assertThat(outcome.errorMessage()).isEqualTo("HTTP 503");
    }

    @Test
    void shouldMarkTimedOutResponseAsDown() throws Exception {
        startServer(exchange -> {
            try {
                Thread.sleep(250);
                respond(exchange, 200);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
            }
        });
        UrlHealthChecker checker = createChecker(Duration.ofMillis(100));

        HealthCheckOutcome outcome = checker.check("http://127.0.0.1:" + httpServer.getAddress().getPort() + "/slow");

        assertThat(outcome.up()).isFalse();
        assertThat(outcome.statusCode()).isNull();
        assertThat(outcome.errorMessage()).isEqualTo("Request timed out");
    }

    @Test
    void shouldRejectInvalidUrls() {
        UrlHealthChecker checker = createChecker(Duration.ofSeconds(1));

        HealthCheckOutcome outcome = checker.check("ht!tp://bad-url");

        assertThat(outcome.up()).isFalse();
        assertThat(outcome.statusCode()).isNull();
        assertThat(outcome.errorMessage()).isEqualTo("Invalid URL");
    }

    private UrlHealthChecker createChecker(Duration readTimeout) {
        MonitorProperties monitorProperties = new MonitorProperties();
        monitorProperties.setConnectTimeout(Duration.ofSeconds(1));
        monitorProperties.setReadTimeout(readTimeout);

        HttpClient httpClient = HttpClient.newBuilder()
                .connectTimeout(monitorProperties.getConnectTimeout())
                .followRedirects(HttpClient.Redirect.NEVER)
                .build();

        return new UrlHealthChecker(httpClient, Clock.systemUTC(), monitorProperties);
    }

    private void startServer(HttpHandler handler) throws IOException {
        httpServer = HttpServer.create(new InetSocketAddress("127.0.0.1", 0), 0);
        httpServer.createContext("/", handler);
        httpServer.setExecutor(Executors.newCachedThreadPool());
        httpServer.start();
    }

    private static void respond(HttpExchange exchange, int statusCode) throws IOException {
        exchange.sendResponseHeaders(statusCode, -1);
        exchange.close();
    }
}
