package com.nightwatch.notification;

import com.nightwatch.common.Severity;

import java.time.Instant;
import java.util.List;

public interface NotificationProvider {

    String channelName();

    boolean isConfigured();

    DeliveryResult send(NotificationMessage message);

    record NotificationMessage(
            String incidentId,
            Severity severity,
            String resourceId,
            String summary,
            Instant detectedAt,
            Double observedValue,
            Double threshold,
            String unit,
            List<String> recommendations,
            String playbookReference,
            String incidentUrl,
            String recipientEmail,
            String recipientTelegramChatId
    ) {
    }

    record DeliveryResult(
            boolean accepted,
            boolean externalDelivery,
            String deliveryStatus,
            String providerMessageId,
            String errorMessage
    ) {
    }
}
