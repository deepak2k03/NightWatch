package com.nightwatch.collector;

import com.nightwatch.common.CorrelationIdFilter;
import jakarta.validation.Valid;
import org.slf4j.MDC;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/webhooks")
public class AlertmanagerWebhookController {

    private final AlertmanagerWebhookService webhookService;

    public AlertmanagerWebhookController(AlertmanagerWebhookService webhookService) {
        this.webhookService = webhookService;
    }

    @PostMapping("/alertmanager")
    public ResponseEntity<WebhookResponse> ingestAlertmanager(
            @Valid @RequestBody AlertmanagerWebhookRequest request
    ) {
        var result = webhookService.process(request);
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        return ResponseEntity.accepted().body(new WebhookResponse(
                correlationId,
                result.processedAlerts(),
                result.createdIncidents(),
                result.updatedIncidents()
        ));
    }

    public record WebhookResponse(
            String correlationId,
            int processedAlerts,
            int createdIncidents,
            int updatedIncidents
    ) {
    }
}
