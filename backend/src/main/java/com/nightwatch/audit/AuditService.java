package com.nightwatch.audit;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.Row;
import com.nightwatch.common.CorrelationIdFilter;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
public class AuditService {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);

    private final CqlSession session;
    private final PreparedStatement insertIncidentEventStmt;
    private final PreparedStatement insertAuditByDayStmt;
    private final PreparedStatement selectEventsByIncidentStmt;
    private final PreparedStatement selectAuditByDayStmt;

    public AuditService(CqlSession session) {
        this.session = session;
        this.insertIncidentEventStmt = session.prepare(
                "INSERT INTO incident_events_by_id " +
                        "(incident_id, event_time, event_id, event_type, actor, previous_status, new_status, correlation_id, details) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.insertAuditByDayStmt = session.prepare(
                "INSERT INTO audit_logs_by_day " +
                        "(bucket_date, event_time, event_id, incident_id, event_type, actor, correlation_id, details) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectEventsByIncidentStmt = session.prepare(
                "SELECT incident_id, event_time, event_id, event_type, actor, previous_status, new_status, correlation_id, details " +
                        "FROM incident_events_by_id WHERE incident_id = ?"
        );
        this.selectAuditByDayStmt = session.prepare(
                "SELECT bucket_date, event_time, event_id, incident_id, event_type, actor, correlation_id, details " +
                        "FROM audit_logs_by_day WHERE bucket_date = ? LIMIT ?"
        );
    }

    public void recordEvent(
            String incidentId,
            String eventType,
            String actor,
            String previousStatus,
            String newStatus,
            String details
    ) {
        Instant now = Instant.now();
        UUID eventId = UUID.randomUUID();
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        if (correlationId == null) {
            correlationId = "";
        }
        String dayBucket = DAY_FMT.format(now);

        session.execute(insertIncidentEventStmt.bind(
                incidentId, now, eventId, eventType, actor, previousStatus, newStatus, correlationId, details
        ));
        session.execute(insertAuditByDayStmt.bind(
                dayBucket, now, eventId, incidentId, eventType, actor, correlationId, details
        ));
    }

    public List<IncidentEventDto> getEventsForIncident(String incidentId) {
        List<IncidentEventDto> events = new ArrayList<>();
        for (Row row : session.execute(selectEventsByIncidentStmt.bind(incidentId))) {
            events.add(new IncidentEventDto(
                    row.getString("incident_id"),
                    row.getInstant("event_time"),
                    row.getUuid("event_id"),
                    row.getString("event_type"),
                    row.getString("actor"),
                    row.getString("previous_status"),
                    row.getString("new_status"),
                    row.getString("correlation_id"),
                    row.getString("details")
            ));
        }
        return events;
    }

    public List<AuditLogDto> getAuditLogsForDay(String bucketDate, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 100);
        List<AuditLogDto> logs = new ArrayList<>();
        for (Row row : session.execute(selectAuditByDayStmt.bind(bucketDate, safeLimit))) {
            logs.add(new AuditLogDto(
                    row.getString("bucket_date"),
                    row.getInstant("event_time"),
                    row.getUuid("event_id"),
                    row.getString("incident_id"),
                    row.getString("event_type"),
                    row.getString("actor"),
                    row.getString("correlation_id"),
                    row.getString("details")
            ));
        }
        return logs;
    }

    public record IncidentEventDto(
            String incidentId,
            Instant eventTime,
            UUID eventId,
            String eventType,
            String actor,
            String previousStatus,
            String newStatus,
            String correlationId,
            String details
    ) {
    }

    public record AuditLogDto(
            String bucketDate,
            Instant eventTime,
            UUID eventId,
            String incidentId,
            String eventType,
            String actor,
            String correlationId,
            String details
    ) {
    }
}
