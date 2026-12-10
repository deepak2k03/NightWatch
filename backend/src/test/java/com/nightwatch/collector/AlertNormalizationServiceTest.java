package com.nightwatch.collector;

import com.nightwatch.common.Severity;
import com.nightwatch.incident.dto.NormalizedAlertCommand;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class AlertNormalizationServiceTest {

    private final AlertNormalizationService service = new AlertNormalizationService();

    @Test
    void normalizesPrometheusCpuAlertAndIgnoresSentinelEndsAt() {
        var alert = new AlertmanagerWebhookRequest.AlertItem(
                "firing",
                Map.of(
                        "alertname", "HighCpuUtilization",
                        "resource_id", "linux-vm-01",
                        "severity", "critical"
                ),
                Map.of(
                        "summary", "High CPU on linux-vm-01",
                        "description", "CPU at 95%",
                        "observed_value", "95.4",
                        "threshold", "85",
                        "unit", "percent"
                ),
                "2026-12-10T10:15:00Z",
                "0001-01-01T00:00:00Z",
                "http://prometheus:9090",
                "fp-123"
        );

        NormalizedAlertCommand cmd = service.normalize(alert);
        assertEquals("HIGH_CPU", cmd.incidentType());
        assertEquals("high_cpu", cmd.playbookId());
        assertEquals("linux-vm-01", cmd.resourceId());
        assertEquals(Severity.CRITICAL, cmd.severity());
        assertEquals(95.4, cmd.observedValue());
        assertEquals(85.0, cmd.threshold());
        assertEquals(Instant.parse("2026-12-10T10:15:00Z"), cmd.startsAt());
        assertNull(cmd.endsAt());
    }

    @Test
    void fallsBackGracefullyForUnknownAlertAndNonNumericValues() {
        var alert = new AlertmanagerWebhookRequest.AlertItem(
                "resolved",
                Map.of("alertname", "CustomQueueDepth", "instance", "worker-02"),
                Map.of("observed_value", "NaN-text"),
                "2026-12-10T10:15:00Z",
                "2026-12-10T10:20:00Z",
                null,
                "fp-999"
        );

        NormalizedAlertCommand cmd = service.normalize(alert);
        assertEquals("CUSTOMQUEUEDEPTH", cmd.incidentType());
        assertEquals("general_triage", cmd.playbookId());
        assertEquals("worker-02", cmd.resourceId());
        assertEquals(Severity.WARNING, cmd.severity());
        assertNull(cmd.observedValue());
        assertEquals(Instant.parse("2026-12-10T10:20:00Z"), cmd.endsAt());
    }
}
