package com.nightwatch.collector;

import com.nightwatch.incident.IncidentService;
import com.nightwatch.incident.dto.NormalizedAlertCommand;
import org.springframework.stereotype.Service;

@Service
public class AlertmanagerWebhookService {

    private final AlertNormalizationService normalizationService;
    private final IncidentService incidentService;

    public AlertmanagerWebhookService(
            AlertNormalizationService normalizationService,
            IncidentService incidentService
    ) {
        this.normalizationService = normalizationService;
        this.incidentService = incidentService;
    }

    public WebhookAckResult process(AlertmanagerWebhookRequest payload) {
        int processed = 0;
        int created = 0;
        int updated = 0;

        for (AlertmanagerWebhookRequest.AlertItem item : payload.alerts()) {
            NormalizedAlertCommand cmd = normalizationService.normalize(item);
            IncidentService.IngestionOutcome outcome = incidentService.ingestNormalizedAlert(cmd);
            processed++;
            if (outcome.created()) {
                created++;
            } else {
                updated++;
            }
        }
        return new WebhookAckResult(processed, created, updated);
    }

    public record WebhookAckResult(int processedAlerts, int createdIncidents, int updatedIncidents) {
    }
}
