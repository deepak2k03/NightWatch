package com.nightwatch.common;

public enum Severity {
    CRITICAL,
    HIGH,
    WARNING,
    INFO;

    public static Severity fromAlertLabel(String raw) {
        if (raw == null || raw.isBlank()) {
            return WARNING;
        }
        return switch (raw.trim().toUpperCase()) {
            case "CRITICAL", "PAGE", "P1" -> CRITICAL;
            case "HIGH", "ERROR", "P2" -> HIGH;
            case "INFO", "INFORMATIONAL", "LOW" -> INFO;
            default -> WARNING;
        };
    }
}
