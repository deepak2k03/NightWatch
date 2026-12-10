package com.nightwatch.resource.dto;

import java.time.Instant;
import java.util.List;
import java.util.Map;

public record ResourceView(
        String resourceId,
        String name,
        String resourceType,
        String environment,
        String hostAddress,
        String healthStatus,
        Map<String, String> metadata,
        Instant createdAt,
        Instant updatedAt,
        List<ResourceOwnerView> owners
) {
    public record ResourceOwnerView(
            String userId,
            String email,
            String fullName,
            String ownershipRole,
            Instant assignedAt
    ) {
    }
}
