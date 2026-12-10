package com.nightwatch.integration.ai;

import java.time.Instant;

public record AiAnalyzeRequest(
        String incident_id,
        String analysis_id,
        String incident_type,
        String resource_id,
        String severity,
        Double observed_value,
        Double threshold,
        String unit,
        String playbook_id,
        String alert_summary,
        Instant detected_at
) {
}
