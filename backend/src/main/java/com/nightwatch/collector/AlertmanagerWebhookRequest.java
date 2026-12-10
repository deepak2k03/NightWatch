package com.nightwatch.collector;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;
import java.util.Map;

public record AlertmanagerWebhookRequest(
        @NotBlank(message = "version is required")
        String version,
        String groupKey,
        @NotBlank(message = "status is required")
        String status,
        String receiver,
        Map<String, String> groupLabels,
        Map<String, String> commonLabels,
        Map<String, String> commonAnnotations,
        String externalURL,
        @NotEmpty(message = "alerts array must not be empty")
        List<@Valid AlertItem> alerts
) {
    public record AlertItem(
            @NotBlank(message = "alert status is required")
            String status,
            @NotEmpty(message = "alert labels must not be empty")
            Map<String, String> labels,
            Map<String, String> annotations,
            @NotBlank(message = "startsAt is required")
            String startsAt,
            String endsAt,
            String generatorURL,
            @NotBlank(message = "fingerprint is required")
            String fingerprint
    ) {
    }
}
