package com.nightwatch.collector;

import com.nightwatch.common.Severity;
import com.nightwatch.incident.dto.NormalizedAlertCommand;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.format.DateTimeParseException;
import java.util.Map;

@Service
public class AlertNormalizationService {

    private static final String SENTINEL_ZERO_TIME = "0001-01-01T00:00:00Z";

    public NormalizedAlertCommand normalize(AlertmanagerWebhookRequest.AlertItem alert) {
        Map<String, String> labels = alert.labels() == null ? Map.of() : alert.labels();
        Map<String, String> annotations = alert.annotations() == null ? Map.of() : alert.annotations();

        String alertName = labels.getOrDefault("alertname", "UnknownAlert");
        String incidentType = resolveIncidentType(labels, alertName);
        String resourceId = labels.getOrDefault("resource_id",
                labels.getOrDefault("instance", "unknown-resource"));
        Severity severity = Severity.fromAlertLabel(labels.get("severity"));
        String playbookId = resolvePlaybookId(labels, incidentType);

        String title = annotations.getOrDefault("summary", alertName + " on " + resourceId);
        String summary = annotations.getOrDefault("description", title);
        Double observedValue = parseDoubleOrNull(annotations.get("observed_value"));
        Double threshold = parseDoubleOrNull(annotations.get("threshold"));
        String unit = annotations.get("unit");

        Instant startsAt = parseInstantOrNull(alert.startsAt());
        Instant endsAt = parseInstantOrNull(alert.endsAt());

        return new NormalizedAlertCommand(
                alert.fingerprint().trim(),
                alert.status().trim().toLowerCase(),
                incidentType,
                resourceId,
                severity,
                title,
                summary,
                observedValue,
                threshold,
                unit,
                playbookId,
                labels,
                annotations,
                startsAt,
                endsAt
        );
    }

    private String resolveIncidentType(Map<String, String> labels, String alertName) {
        String explicit = labels.get("incident_type");
        if (explicit != null && !explicit.isBlank()) {
            return explicit.trim().toUpperCase();
        }
        return switch (alertName) {
            case "HighCpuUtilization" -> "HIGH_CPU";
            case "ServiceUnavailable" -> "SERVICE_DOWN";
            case "HighDiskUtilization" -> "HIGH_DISK";
            default -> alertName.toUpperCase().replace('-', '_');
        };
    }

    private String resolvePlaybookId(Map<String, String> labels, String incidentType) {
        String explicit = labels.get("playbook_id");
        if (explicit != null && !explicit.isBlank()) {
            return explicit.trim().toLowerCase();
        }
        return switch (incidentType) {
            case "HIGH_CPU" -> "high_cpu";
            case "SERVICE_DOWN" -> "service_down";
            case "HIGH_DISK" -> "disk_full";
            default -> "general_triage";
        };
    }

    private Double parseDoubleOrNull(String raw) {
        if (raw == null || raw.isBlank()) {
            return null;
        }
        try {
            return Double.parseDouble(raw.trim());
        } catch (NumberFormatException ex) {
            return null;
        }
    }

    private Instant parseInstantOrNull(String raw) {
        if (raw == null || raw.isBlank() || SENTINEL_ZERO_TIME.equals(raw.trim())) {
            return null;
        }
        try {
            return Instant.parse(raw.trim());
        } catch (DateTimeParseException ex) {
            return null;
        }
    }
}
