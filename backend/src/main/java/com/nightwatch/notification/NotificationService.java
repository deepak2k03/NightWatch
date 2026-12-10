package com.nightwatch.notification;

import com.nightwatch.audit.AuditService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.user.UserService;
import com.nightwatch.user.UserStore;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;
import java.util.function.Function;
import java.util.stream.Collectors;

@Service
public class NotificationService {

    private static final Logger log = LoggerFactory.getLogger(NotificationService.class);

    private final Map<String, NotificationProvider> providersByChannel;
    private final NotificationStore notificationStore;
    private final UserService userService;
    private final AuditService auditService;
    private final NightWatchProperties properties;
    private final List<String> activeChannels;

    public NotificationService(
            List<NotificationProvider> providers,
            NotificationStore notificationStore,
            UserService userService,
            AuditService auditService,
            NightWatchProperties properties
    ) {
        this.providersByChannel = providers.stream()
                .collect(Collectors.toMap(p -> p.channelName().toLowerCase(), Function.identity()));
        this.notificationStore = notificationStore;
        this.userService = userService;
        this.auditService = auditService;
        this.properties = properties;
        this.activeChannels = new CopyOnWriteArrayList<>(
                properties.getNotifications().getProviders().stream()
                        .map(String::trim)
                        .map(String::toLowerCase)
                        .filter(s -> !s.isBlank())
                        .toList()
        );
    }

    public List<String> getActiveChannels() {
        return List.copyOf(activeChannels);
    }

    public List<String> updateActiveChannels(List<String> requested, String actor) {
        List<String> valid = requested.stream()
                .map(String::trim)
                .map(String::toLowerCase)
                .filter(providersByChannel::containsKey)
                .distinct()
                .toList();
        if (valid.isEmpty()) {
            throw new IllegalArgumentException("At least one supported notification provider is required");
        }
        activeChannels.clear();
        activeChannels.addAll(valid);
        auditService.recordEvent(
                "ADMIN-SETTINGS-NOTIFICATIONS",
                "NOTIFICATION_CHANNELS_UPDATED",
                actor,
                null,
                null,
                "Updated active notification channels=" + valid
        );
        return getActiveChannels();
    }

    public List<ChannelStatusView> getProviderStatuses() {
        return providersByChannel.values().stream()
                .map(p -> new ChannelStatusView(
                        p.channelName(),
                        activeChannels.contains(p.channelName()),
                        p.isConfigured()
                ))
                .toList();
    }

    public void notifyIncident(
            IncidentRecord incident,
            String triggerType,
            List<String> recommendations,
            String playbookReference
    ) {
        Optional<UserStore.UserEntity> assignee = incident.assignedEngineerId() == null
                ? Optional.empty()
                : userService.findEntityById(incident.assignedEngineerId());

        String recipientEmail = assignee.map(UserStore.UserEntity::email).orElse(null);
        String recipientTg = assignee.map(UserStore.UserEntity::telegramChatId).orElse(null);
        String incidentUrl = properties.getNotifications().getBaseUrl().replaceAll("/+$", "")
                + "/incidents/" + incident.incidentId();

        NotificationProvider.NotificationMessage msg = new NotificationProvider.NotificationMessage(
                incident.incidentId(),
                incident.severity(),
                incident.resourceId(),
                incident.summary(),
                incident.detectedAt(),
                incident.observedValue(),
                incident.threshold(),
                incident.unit(),
                recommendations,
                playbookReference,
                incidentUrl,
                recipientEmail,
                recipientTg
        );

        List<NotificationStore.NotificationLogDto> existingLogs = notificationStore.findByIncident(incident.incidentId());

        for (String channel : activeChannels) {
            NotificationProvider provider = providersByChannel.get(channel);
            if (provider == null) {
                continue;
            }
            String recipientLabel = resolveRecipientLabel(channel, recipientEmail, recipientTg);
            String dedupKey = incident.incidentId() + ":" + triggerType + ":" + channel + ":" + recipientLabel;
            boolean alreadySent = existingLogs.stream().anyMatch(l ->
                    dedupKey.equals(l.dedupKey())
                            && ("DELIVERED".equals(l.deliveryStatus()) || "LOGGED_DEV_ONLY".equals(l.deliveryStatus()))
            );
            if (alreadySent) {
                continue;
            }

            NotificationProvider.DeliveryResult result = null;
            int attempts = 0;
            for (int attempt = 1; attempt <= 2; attempt++) {
                attempts = attempt;
                result = provider.send(msg);
                if (result.accepted()) {
                    break;
                }
            }
            String finalStatus = (result != null && result.accepted())
                    ? (result.externalDelivery() ? "DELIVERED" : "LOGGED_DEV_ONLY")
                    : "FAILED";

            notificationStore.saveLog(new NotificationStore.NotificationLogDto(
                    incident.incidentId(),
                    Instant.now(),
                    UUID.randomUUID(),
                    channel,
                    recipientLabel,
                    finalStatus,
                    dedupKey,
                    attempts,
                    result == null ? null : result.providerMessageId(),
                    result == null ? "Unknown delivery error" : result.errorMessage()
            ));

            auditService.recordEvent(
                    incident.incidentId(),
                    "NOTIFICATION_" + finalStatus,
                    "notification-service",
                    null,
                    null,
                    "channel=" + channel + " recipient=" + recipientLabel + " attempts=" + attempts
                            + (result != null && result.errorMessage() != null ? " error=" + result.errorMessage() : "")
            );
            if ("FAILED".equals(finalStatus)) {
                log.warn("Notification failed incidentId={} channel={} reason={}",
                        incident.incidentId(), channel, result == null ? "null" : result.errorMessage());
            }
        }
    }

    private String resolveRecipientLabel(String channel, String email, String tgChatId) {
        return switch (channel) {
            case "smtp" -> (email != null && !email.isBlank()) ? email : "unassigned-no-email";
            case "telegram" -> {
                if (tgChatId != null && !tgChatId.isBlank()) yield tgChatId;
                String fallback = properties.getNotifications().getTelegramDefaultChatId();
                yield (fallback != null && !fallback.isBlank()) ? fallback : "unassigned-no-chat-id";
            }
            default -> (email != null && !email.isBlank()) ? email : "dev-console";
        };
    }

    public record ChannelStatusView(String channel, boolean enabled, boolean configured) {
    }
}
