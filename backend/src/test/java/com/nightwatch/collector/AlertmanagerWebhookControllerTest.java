package com.nightwatch.collector;

import com.nightwatch.config.JwtTokenService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.config.SecurityConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(AlertmanagerWebhookController.class)
@Import({SecurityConfig.class, JwtTokenService.class})
@EnableConfigurationProperties(NightWatchProperties.class)
@ActiveProfiles("test")
class AlertmanagerWebhookControllerTest {

    private static final String VALID_PAYLOAD = """
            {
              "version": "4",
              "status": "firing",
              "alerts": [
                {
                  "status": "firing",
                  "labels": {
                    "alertname": "ServiceUnavailable",
                    "resource_id": "demo-nginx",
                    "severity": "critical"
                  },
                  "annotations": {
                    "summary": "demo-nginx is down"
                  },
                  "startsAt": "2026-12-10T10:15:00Z",
                  "fingerprint": "fp-nginx-1"
                }
              ]
            }
            """;

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private AlertmanagerWebhookService webhookService;

    @Test
    void rejectsUnauthorizedWebhookRequest() throws Exception {
        mockMvc.perform(post("/api/v1/webhooks/alertmanager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Webhook-Token", "wrong-token")
                        .content(VALID_PAYLOAD))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void acceptsValidWebhookWithBearerTokenAndCorrelationId() throws Exception {
        when(webhookService.process(any()))
                .thenReturn(new AlertmanagerWebhookService.WebhookAckResult(1, 1, 0));

        mockMvc.perform(post("/api/v1/webhooks/alertmanager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("Authorization", "Bearer change-me-alertmanager-webhook-token")
                        .header("X-Correlation-ID", "corr-123")
                        .content(VALID_PAYLOAD))
                .andExpect(status().isAccepted())
                .andExpect(header().string("X-Correlation-ID", "corr-123"))
                .andExpect(jsonPath("$.processedAlerts").value(1))
                .andExpect(jsonPath("$.createdIncidents").value(1));
    }

    @Test
    void rejectsEmptyAlertsArrayWithBadRequest() throws Exception {
        mockMvc.perform(post("/api/v1/webhooks/alertmanager")
                        .contentType(MediaType.APPLICATION_JSON)
                        .header("X-Webhook-Token", "change-me-alertmanager-webhook-token")
                        .content("""
                                {"version":"4","status":"firing","alerts":[]}
                                """))
                .andExpect(status().isBadRequest());
    }
}
