package com.mts.urlmonitor.controller;

import com.mts.urlmonitor.dto.CreateMonitoredUrlRequest;
import com.mts.urlmonitor.dto.HealthCheckHistoryPageResponse;
import com.mts.urlmonitor.dto.MonitoredUrlResponse;
import com.mts.urlmonitor.service.MonitoredUrlService;
import jakarta.validation.Valid;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RequiredArgsConstructor
@RestController
@RequestMapping("/api/urls")
public class MonitoredUrlController {

    private final MonitoredUrlService monitoredUrlService;

    @PostMapping
    public ResponseEntity<MonitoredUrlResponse> registerUrl(@Valid @RequestBody CreateMonitoredUrlRequest request) {
        MonitoredUrlResponse response = monitoredUrlService.registerAndCheckNow(request.url());
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping
    public List<MonitoredUrlResponse> listUrls() {
        return monitoredUrlService.listActiveUrls();
    }

    @GetMapping("/{id}/history")
    public HealthCheckHistoryPageResponse getHistory(
            @PathVariable Long id,
            @RequestParam(required = false) String cursor
    ) {
        return monitoredUrlService.getRecentHistory(id, cursor);
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<Void> deleteUrl(@PathVariable Long id) {
        monitoredUrlService.deactivate(id);
        return ResponseEntity.noContent().build();
    }

    @PostMapping("/{id}/check-now")
    public MonitoredUrlResponse checkNow(@PathVariable Long id) {
        return monitoredUrlService.checkNow(id);
    }
}
