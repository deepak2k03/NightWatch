package com.nightwatch.incident.dto;

import com.nightwatch.audit.AuditService;

import java.time.Instant;
import java.util.List;

public record IncidentDetailResponse(
        IncidentRecord incident,
        List<RecommendationView> recommendations,
        List<AuditService.IncidentEventDto> timeline
) {
    public record RecommendationView(
            String analysisId,
            Instant createdAt,
            String status,
            String summary,
            List<String> observedFacts,
            List<String> possibleCauses,
            String recommendationsJson,
            String playbookId,
            String playbookVersion,
            boolean requiresHumanIntervention,
            String modelUsed,
            String errorReason
    ) {
    }
}
