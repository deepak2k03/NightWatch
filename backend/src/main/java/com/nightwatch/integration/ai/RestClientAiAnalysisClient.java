package com.nightwatch.integration.ai;

import com.nightwatch.common.CorrelationIdFilter;
import com.nightwatch.config.NightWatchProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.MediaType;
import org.springframework.http.client.SimpleClientHttpRequestFactory;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.time.Duration;

@Component
public class RestClientAiAnalysisClient implements AiAnalysisClient {

    private static final Logger log = LoggerFactory.getLogger(RestClientAiAnalysisClient.class);

    private final RestClient restClient;
    private final NightWatchProperties properties;

    public RestClientAiAnalysisClient(NightWatchProperties properties) {
        this.properties = properties;
        SimpleClientHttpRequestFactory requestFactory = new SimpleClientHttpRequestFactory();
        requestFactory.setConnectTimeout(Duration.ofMillis(properties.getAiService().getConnectTimeoutMs()));
        requestFactory.setReadTimeout(Duration.ofMillis(properties.getAiService().getReadTimeoutMs()));
        this.restClient = RestClient.builder()
                .baseUrl(properties.getAiService().getBaseUrl())
                .requestFactory(requestFactory)
                .build();
    }

    @Override
    public AiAnalyzeResponse analyze(AiAnalyzeRequest request, String correlationId) {
        int maxAttempts = Math.max(1, properties.getAiService().getMaxRetries() + 1);
        RestClientException lastException = null;

        for (int attempt = 1; attempt <= maxAttempts; attempt++) {
            try {
                AiAnalyzeResponse response = restClient.post()
                        .uri("/internal/v1/analyze")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Internal-Token", properties.getSecurity().getInternalApiToken())
                        .header(CorrelationIdFilter.HEADER_NAME, correlationId == null ? "" : correlationId)
                        .body(request)
                        .retrieve()
                        .body(AiAnalyzeResponse.class);
                if (response == null) {
                    throw new AiAnalysisUnavailableException("Empty response returned from ai-service");
                }
                return response;
            } catch (RestClientException ex) {
                lastException = ex;
                log.warn("AI service call failed attempt={}/{} incidentId={} reason={}",
                        attempt, maxAttempts, request.incident_id(), ex.getMessage());
                if (attempt < maxAttempts) {
                    sleepBackoff(attempt);
                }
            }
        }
        throw new AiAnalysisUnavailableException(
                "AI service unreachable after " + maxAttempts + " attempts", lastException
        );
    }

    protected void sleepBackoff(int attempt) {
        try {
            Thread.sleep(Math.min(5000L, 1000L * (1L << (attempt - 1))));
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}
