package com.nightwatch.integration.ai;

import java.util.List;

public record AiAnalyzeResponse(
        String incident_id,
        String analysis_id,
        String status,
        String summary,
        List<String> observed_facts,
        List<String> possible_causes,
        List<RecommendationStep> recommendations,
        String playbook_id,
        String playbook_version,
        boolean requires_human_intervention,
        String model_used,
        String error_reason
) {
    public record RecommendationStep(
            int step,
            String action,
            String risk,
            String reason
    ) {
    }
}
