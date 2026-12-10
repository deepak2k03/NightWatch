package com.nightwatch.incident.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record ResolveIncidentRequest(
        @NotBlank(message = "Resolution summary is required")
        @Size(min = 5, max = 2000, message = "Resolution summary must be between 5 and 2000 characters")
        String resolutionSummary
) {
}
