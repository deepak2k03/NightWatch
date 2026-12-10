package com.nightwatch.user.dto;

import com.nightwatch.common.Role;
import jakarta.validation.constraints.Email;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

public record CreateUserRequest(
        @NotBlank(message = "email is required")
        @Email(message = "email must be valid")
        String email,
        @NotBlank(message = "fullName is required")
        @Size(min = 2, max = 120)
        String fullName,
        @NotBlank(message = "password is required")
        @Size(min = 8, max = 128, message = "password must be at least 8 characters")
        String password,
        @NotNull(message = "role is required")
        Role role,
        @Size(max = 64)
        String telegramChatId
) {
}
