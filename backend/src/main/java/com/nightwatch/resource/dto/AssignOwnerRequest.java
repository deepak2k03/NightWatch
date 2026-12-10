package com.nightwatch.resource.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;

public record AssignOwnerRequest(
        @NotBlank(message = "userId is required")
        String userId,
        @NotBlank(message = "ownershipRole is required")
        @Pattern(regexp = "PRIMARY|SECONDARY", message = "ownershipRole must be PRIMARY or SECONDARY")
        String ownershipRole
) {
}
