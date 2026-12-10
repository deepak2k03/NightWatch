package com.nightwatch.notification;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/v1/settings/notifications")
public class NotificationSettingsController {

    private final NotificationService notificationService;

    public NotificationSettingsController(NotificationService notificationService) {
        this.notificationService = notificationService;
    }

    @GetMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<NotificationService.ChannelStatusView> getNotificationSettings() {
        return notificationService.getProviderStatuses();
    }

    @PutMapping
    @PreAuthorize("hasRole('ADMIN')")
    public List<NotificationService.ChannelStatusView> updateNotificationSettings(
            @Valid @RequestBody UpdateChannelsRequest request,
            Authentication authentication
    ) {
        notificationService.updateActiveChannels(request.channels(), authentication.getName());
        return notificationService.getProviderStatuses();
    }

    public record UpdateChannelsRequest(
            @NotEmpty(message = "channels must not be empty")
            List<String> channels
    ) {
    }
}
