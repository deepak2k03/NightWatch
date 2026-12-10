package com.nightwatch.integration.ai;

public class AiAnalysisUnavailableException extends RuntimeException {
    public AiAnalysisUnavailableException(String message, Throwable cause) {
        super(message, cause);
    }

    public AiAnalysisUnavailableException(String message) {
        super(message);
    }
}
