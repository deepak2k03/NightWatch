package com.nightwatch.user.dto;

import com.nightwatch.common.Role;

import java.time.Instant;

public record UserSummary(
        String userId,
        String email,
        String fullName,
        Role role,
        String telegramChatId,
        boolean active,
        Instant createdAt
) {
}
