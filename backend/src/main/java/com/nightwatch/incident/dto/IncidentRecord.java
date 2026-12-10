package com.nightwatch.incident.dto;

import com.nightwatch.common.Severity;
import com.nightwatch.incident.IncidentStatus;

import java.time.Instant;
import java.util.Map;

public record IncidentRecord(
        String incidentId,
        String fingerprint,
        String incidentType,
        String resourceId,
        Severity severity,
        IncidentStatus status,
        String title,
        String summary,
        Double observedValue,
        Double threshold,
        String unit,
        String playbookId,
        String assignedEngineerId,
        Map<String, String> labels,
        Map<String, String> annotations,
        String correlationId,
        Instant detectedAt,
        Instant lastSeenAt,
        Instant acknowledgedAt,
        Instant resolvedAt,
        Instant recoveredAt,
        String resolutionSummary,
        Instant updatedAt,
        long version
) {
}
