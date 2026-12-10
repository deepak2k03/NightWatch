package com.nightwatch.incident.dto;

import jakarta.validation.constraints.Size;

public record AcknowledgeIncidentRequest(
        @Size(max = 1000, message = "Note must not exceed 1000 characters")
        String note
) {
}
