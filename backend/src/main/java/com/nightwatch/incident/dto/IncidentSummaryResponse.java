package com.nightwatch.incident.dto;

import java.util.Map;

public record IncidentSummaryResponse(
        long totalOpen,
        long criticalOpen,
        long analyzing,
        long awaitingEngineer,
        long escalated,
        long resolvedToday,
        long autoClosedToday,
        Map<String, Long> byStatus
) {
}
