package com.nightwatch.integration.ai;

public interface AiAnalysisClient {
    AiAnalyzeResponse analyze(AiAnalyzeRequest request, String correlationId);
}
