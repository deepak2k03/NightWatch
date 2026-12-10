package com.nightwatch.incident;

public enum IncidentStatus {
    NEW,
    ANALYZING,
    RECOMMENDATION_READY,
    AWAITING_ENGINEER,
    ACKNOWLEDGED,
    RESOLVED,
    ESCALATED,
    AUTO_CLOSED;

    public boolean isTerminal() {
        return this == RESOLVED || this == AUTO_CLOSED;
    }
}
