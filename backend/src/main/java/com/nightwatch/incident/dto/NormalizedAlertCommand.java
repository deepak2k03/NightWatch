package com.nightwatch.incident.dto;

import com.nightwatch.common.Severity;

import java.time.Instant;
import java.util.Map;

public record NormalizedAlertCommand(
        String fingerprint,
        String status,
        String incidentType,
        String resourceId,
        Severity severity,
        String title,
        String summary,
        Double observedValue,
        Double threshold,
        String unit,
        String playbookId,
        Map<String, String> labels,
        Map<String, String> annotations,
        Instant startsAt,
        Instant endsAt
) {
}
