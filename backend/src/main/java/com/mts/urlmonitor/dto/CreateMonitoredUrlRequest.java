package com.mts.urlmonitor.dto;

import com.mts.urlmonitor.validation.ValidHttpUrl;
import jakarta.validation.constraints.NotBlank;

public record CreateMonitoredUrlRequest(
        @NotBlank(message = "URL is required")
        @ValidHttpUrl
        String url
) {
}
