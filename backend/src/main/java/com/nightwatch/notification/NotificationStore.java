package com.nightwatch.notification;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Repository
public class NotificationStore {

    private final CqlSession session;
    private final PreparedStatement insertNotification;
    private final PreparedStatement selectByIncident;

    public NotificationStore(CqlSession session) {
        this.session = session;
        this.insertNotification = session.prepare(
                "INSERT INTO notifications_by_incident (" +
                        "incident_id, created_at, notification_id, channel, recipient, delivery_status, " +
                        "dedup_key, attempt_count, provider_message_id, error_message" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectByIncident = session.prepare(
                "SELECT incident_id, created_at, notification_id, channel, recipient, delivery_status, " +
                        "dedup_key, attempt_count, provider_message_id, error_message " +
                        "FROM notifications_by_incident WHERE incident_id = ?"
        );
    }

    public void saveLog(NotificationLogDto dto) {
        session.execute(insertNotification.bind(
                dto.incidentId(),
                dto.createdAt(),
                dto.notificationId(),
                dto.channel(),
                dto.recipient(),
                dto.deliveryStatus(),
                dto.dedupKey(),
                dto.attemptCount(),
                dto.providerMessageId(),
                dto.errorMessage()
        ));
    }

    public List<NotificationLogDto> findByIncident(String incidentId) {
        List<NotificationLogDto> list = new ArrayList<>();
        for (Row row : session.execute(selectByIncident.bind(incidentId))) {
            list.add(new NotificationLogDto(
                    row.getString("incident_id"),
                    row.getInstant("created_at"),
                    row.getUuid("notification_id"),
                    row.getString("channel"),
                    row.getString("recipient"),
                    row.getString("delivery_status"),
                    row.getString("dedup_key"),
                    row.getInt("attempt_count"),
                    row.getString("provider_message_id"),
                    row.getString("error_message")
            ));
        }
        return list;
    }

    public record NotificationLogDto(
            String incidentId,
            Instant createdAt,
            UUID notificationId,
            String channel,
            String recipient,
            String deliveryStatus,
            String dedupKey,
            int attemptCount,
            String providerMessageId,
            String errorMessage
    ) {
    }
}
