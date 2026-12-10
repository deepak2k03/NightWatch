package com.nightwatch.notification;

public final class NotificationFormatter {

    private NotificationFormatter() {
    }

    public static String formatPlainText(NotificationProvider.NotificationMessage msg) {
        StringBuilder sb = new StringBuilder();
        sb.append("NightWatch Incident Alert\n")
                .append("Incident ID: ").append(msg.incidentId()).append('\n')
                .append("Severity: ").append(msg.severity()).append('\n')
                .append("Resource: ").append(msg.resourceId()).append('\n')
                .append("Detected At: ").append(msg.detectedAt()).append('\n')
                .append("Summary: ").append(msg.summary()).append('\n');

        if (msg.observedValue() != null || msg.threshold() != null) {
            sb.append("Metrics: observed=").append(msg.observedValue())
                    .append(", threshold=").append(msg.threshold())
                    .append(msg.unit() == null ? "" : " " + msg.unit())
                    .append('\n');
        }
        sb.append("Playbook: ").append(msg.playbookReference()).append('\n');

        if (msg.recommendations() != null && !msg.recommendations().isEmpty()) {
            sb.append("Recommended Actions:\n");
            for (String rec : msg.recommendations()) {
                sb.append("  - ").append(rec).append('\n');
            }
        }
        sb.append("Details: ").append(msg.incidentUrl());
        return sb.toString();
    }
}
