package com.nightwatch.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

import java.util.Map;

public record UpsertResourceRequest(
        @NotBlank(message = "resourceId is required")
        @Size(max = 128)
        String resourceId,
        @NotBlank(message = "name is required")
        @Size(max = 120)
        String name,
        @NotBlank(message = "resourceType is required")
        @Size(max = 64)
        String resourceType,
        @NotBlank(message = "environment is required")
        @Size(max = 64)
        String environment,
        @NotBlank(message = "hostAddress is required")
        @Size(max = 256)
        String hostAddress,
        @Size(max = 32)
        String healthStatus,
        Map<String, String> metadata
) {
}
