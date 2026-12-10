package com.nightwatch.notification;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.util.UUID;

@Component
public class LoggingNotificationProvider implements NotificationProvider {

    private static final Logger log = LoggerFactory.getLogger(LoggingNotificationProvider.class);

    @Override
    public String channelName() {
        return "log";
    }

    @Override
    public boolean isConfigured() {
        return true;
    }

    @Override
    public DeliveryResult send(NotificationMessage message) {
        log.info(
                "[DEV_NOTIFICATION_ONLY] incidentId={} severity={} resource={} playbook={} url={} summary={}",
                message.incidentId(),
                message.severity(),
                message.resourceId(),
                message.playbookReference(),
                message.incidentUrl(),
                message.summary()
        );
        // Explicitly distinct from DELIVERED so logged notifications are never confused with external delivery
        return new DeliveryResult(
                true,
                false,
                "LOGGED_DEV_ONLY",
                "log-" + UUID.randomUUID().toString().substring(0, 8),
                null
        );
    }
}
