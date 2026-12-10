package com.nightwatch.incident;

import com.datastax.oss.driver.api.core.CqlSession;
import com.datastax.oss.driver.api.core.cql.PreparedStatement;
import com.datastax.oss.driver.api.core.cql.ResultSet;
import com.datastax.oss.driver.api.core.cql.Row;
import com.nightwatch.common.Severity;
import com.nightwatch.incident.dto.IncidentDetailResponse;
import com.nightwatch.incident.dto.IncidentRecord;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;

@Repository
public class IncidentStore {

    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);

    private final CqlSession session;
    private final PreparedStatement insertActiveFingerprintLwt;
    private final PreparedStatement selectActiveFingerprint;
    private final PreparedStatement deleteActiveFingerprintLwt;
    private final PreparedStatement insertIncident;
    private final PreparedStatement selectIncidentById;
    private final PreparedStatement updateLastSeen;
    private final PreparedStatement updateIncidentStatusLwt;
    private final PreparedStatement insertByStatusBucket;
    private final PreparedStatement deleteByStatusBucket;
    private final PreparedStatement selectByStatusBucket;
    private final PreparedStatement insertByResource;
    private final PreparedStatement selectByResource;
    private final PreparedStatement insertByEngineer;
    private final PreparedStatement insertQueue;
    private final PreparedStatement selectQueueShard;
    private final PreparedStatement claimQueueLwt;
    private final PreparedStatement releaseOrRescheduleQueueLwt;
    private final PreparedStatement deleteQueueEntry;
    private final PreparedStatement insertRecommendation;
    private final PreparedStatement selectRecommendations;

    public IncidentStore(CqlSession session) {
        this.session = session;
        this.insertActiveFingerprintLwt = session.prepare(
                "INSERT INTO active_incidents_by_fingerprint (fingerprint, incident_id, resource_id, incident_type, created_at) " +
                        "VALUES (?, ?, ?, ?, ?) IF NOT EXISTS"
        );
        this.selectActiveFingerprint = session.prepare(
                "SELECT fingerprint, incident_id, resource_id, incident_type, created_at FROM active_incidents_by_fingerprint WHERE fingerprint = ?"
        );
        this.deleteActiveFingerprintLwt = session.prepare(
                "DELETE FROM active_incidents_by_fingerprint WHERE fingerprint = ? IF incident_id = ?"
        );
        this.insertIncident = session.prepare(
                "INSERT INTO incidents_by_id (" +
                        "incident_id, fingerprint, incident_type, resource_id, severity, status, title, summary, " +
                        "observed_value, threshold, unit, playbook_id, assigned_engineer_id, labels, annotations, " +
                        "correlation_id, detected_at, last_seen_at, updated_at, version" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectIncidentById = session.prepare(
                "SELECT * FROM incidents_by_id WHERE incident_id = ?"
        );
        this.updateLastSeen = session.prepare(
                "UPDATE incidents_by_id SET last_seen_at = ?, updated_at = ? WHERE incident_id = ?"
        );
        this.updateIncidentStatusLwt = session.prepare(
                "UPDATE incidents_by_id SET status = ?, acknowledged_at = ?, resolved_at = ?, recovered_at = ?, " +
                        "resolution_summary = ?, updated_at = ?, version = ? " +
                        "WHERE incident_id = ? IF status = ? AND version = ?"
        );
        this.insertByStatusBucket = session.prepare(
                "INSERT INTO incidents_by_status_bucket (status, bucket_date, detected_at, incident_id, resource_id, incident_type, severity, assigned_engineer_id, title) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.deleteByStatusBucket = session.prepare(
                "DELETE FROM incidents_by_status_bucket WHERE status = ? AND bucket_date = ? AND detected_at = ? AND incident_id = ?"
        );
        this.selectByStatusBucket = session.prepare(
                "SELECT status, bucket_date, detected_at, incident_id, resource_id, incident_type, severity, assigned_engineer_id, title " +
                        "FROM incidents_by_status_bucket WHERE status = ? AND bucket_date = ? LIMIT ?"
        );
        this.insertByResource = session.prepare(
                "INSERT INTO incidents_by_resource (resource_id, bucket_month, detected_at, incident_id, incident_type, severity, status, title) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectByResource = session.prepare(
                "SELECT resource_id, bucket_month, detected_at, incident_id, incident_type, severity, status, title " +
                        "FROM incidents_by_resource WHERE resource_id = ? AND bucket_month = ? LIMIT ?"
        );
        this.insertByEngineer = session.prepare(
                "INSERT INTO incidents_by_engineer (assigned_engineer_id, bucket_month, detected_at, incident_id, resource_id, incident_type, severity, status, title) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.insertQueue = session.prepare(
                "INSERT INTO incident_queue_by_bucket (shard_bucket, next_attempt_at, incident_id, state, lease_owner, lease_expires_at, retry_count, last_error, created_at) " +
                        "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectQueueShard = session.prepare(
                "SELECT shard_bucket, next_attempt_at, incident_id, state, lease_owner, lease_expires_at, retry_count, last_error, created_at " +
                        "FROM incident_queue_by_bucket WHERE shard_bucket = ? LIMIT ?"
        );
        this.claimQueueLwt = session.prepare(
                "UPDATE incident_queue_by_bucket SET state = 'CLAIMED', lease_owner = ?, lease_expires_at = ? " +
                        "WHERE shard_bucket = ? AND next_attempt_at = ? AND incident_id = ? IF lease_owner = null"
        );
        this.releaseOrRescheduleQueueLwt = session.prepare(
                "DELETE FROM incident_queue_by_bucket WHERE shard_bucket = ? AND next_attempt_at = ? AND incident_id = ? " +
                        "IF lease_owner = ? AND lease_expires_at = ?"
        );
        this.deleteQueueEntry = session.prepare(
                "DELETE FROM incident_queue_by_bucket WHERE shard_bucket = ? AND next_attempt_at = ? AND incident_id = ?"
        );
        this.insertRecommendation = session.prepare(
                "INSERT INTO recommendations_by_incident (" +
                        "incident_id, created_at, analysis_id, status, summary, observed_facts, possible_causes, " +
                        "recommendations_json, playbook_id, playbook_version, requires_human_intervention, model_used, error_reason" +
                        ") VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?, ?)"
        );
        this.selectRecommendations = session.prepare(
                "SELECT * FROM recommendations_by_incident WHERE incident_id = ?"
        );
    }

    public boolean tryClaimActiveFingerprint(String fingerprint, String incidentId, String resourceId, String incidentType, Instant now) {
        ResultSet rs = session.execute(insertActiveFingerprintLwt.bind(fingerprint, incidentId, resourceId, incidentType, now));
        return rs.wasApplied();
    }

    public Optional<String> findActiveIncidentIdByFingerprint(String fingerprint) {
        Row row = session.execute(selectActiveFingerprint.bind(fingerprint)).one();
        return row == null ? Optional.empty() : Optional.ofNullable(row.getString("incident_id"));
    }

    public void releaseActiveFingerprint(String fingerprint, String incidentId) {
        session.execute(deleteActiveFingerprintLwt.bind(fingerprint, incidentId));
    }

    public void insertNewIncident(IncidentRecord record, String shardBucket) {
        session.execute(insertIncident.bind(
                record.incidentId(),
                record.fingerprint(),
                record.incidentType(),
                record.resourceId(),
                record.severity().name(),
                record.status().name(),
                record.title(),
                record.summary(),
                record.observedValue(),
                record.threshold(),
                record.unit(),
                record.playbookId(),
                record.assignedEngineerId(),
                record.labels(),
                record.annotations(),
                record.correlationId(),
                record.detectedAt(),
                record.lastSeenAt(),
                record.updatedAt(),
                record.version()
        ));
        writeProjections(record);
        session.execute(insertQueue.bind(
                shardBucket,
                record.detectedAt(),
                record.incidentId(),
                "PENDING",
                null,
                null,
                0,
                null,
                record.detectedAt()
        ));
    }

    public void updateLastSeenAt(String incidentId, Instant lastSeenAt) {
        session.execute(updateLastSeen.bind(lastSeenAt, Instant.now(), incidentId));
    }

    public Optional<IncidentRecord> findById(String incidentId) {
        Row row = session.execute(selectIncidentById.bind(incidentId)).one();
        return row == null ? Optional.empty() : Optional.of(mapIncident(row));
    }

    public boolean transitionIncidentLwt(
            IncidentRecord current,
            IncidentStatus nextStatus,
            Instant acknowledgedAt,
            Instant resolvedAt,
            Instant recoveredAt,
            String resolutionSummary
    ) {
        Instant now = Instant.now();
        long nextVersion = current.version() + 1;
        ResultSet rs = session.execute(updateIncidentStatusLwt.bind(
                nextStatus.name(),
                acknowledgedAt,
                resolvedAt,
                recoveredAt,
                resolutionSummary,
                now,
                nextVersion,
                current.incidentId(),
                current.status().name(),
                current.version()
        ));
        if (!rs.wasApplied()) {
            return false;
        }
        String dayBucket = DAY_FMT.format(current.detectedAt());
        session.execute(deleteByStatusBucket.bind(
                current.status().name(), dayBucket, current.detectedAt(), current.incidentId()
        ));
        IncidentRecord updated = new IncidentRecord(
                current.incidentId(), current.fingerprint(), current.incidentType(), current.resourceId(),
                current.severity(), nextStatus, current.title(), current.summary(),
                current.observedValue(), current.threshold(), current.unit(), current.playbookId(),
                current.assignedEngineerId(), current.labels(), current.annotations(), current.correlationId(),
                current.detectedAt(), current.lastSeenAt(), acknowledgedAt, resolvedAt, recoveredAt,
                resolutionSummary, now, nextVersion
        );
        writeProjections(updated);
        if (nextStatus.isTerminal()) {
            releaseActiveFingerprint(current.fingerprint(), current.incidentId());
        }
        return true;
    }

    public void syncProjectionsForIncident(IncidentRecord authoritative, IncidentStatus staleStatusIfKnown) {
        String dayBucket = DAY_FMT.format(authoritative.detectedAt());
        if (staleStatusIfKnown != null && staleStatusIfKnown != authoritative.status()) {
            session.execute(deleteByStatusBucket.bind(
                    staleStatusIfKnown.name(), dayBucket, authoritative.detectedAt(), authoritative.incidentId()
            ));
        }
        writeProjections(authoritative);
    }

    private void writeProjections(IncidentRecord record) {
        String dayBucket = DAY_FMT.format(record.detectedAt());
        String monthBucket = MONTH_FMT.format(record.detectedAt());
        session.execute(insertByStatusBucket.bind(
                record.status().name(),
                dayBucket,
                record.detectedAt(),
                record.incidentId(),
                record.resourceId(),
                record.incidentType(),
                record.severity().name(),
                record.assignedEngineerId(),
                record.title()
        ));
        session.execute(insertByResource.bind(
                record.resourceId(),
                monthBucket,
                record.detectedAt(),
                record.incidentId(),
                record.incidentType(),
                record.severity().name(),
                record.status().name(),
                record.title()
        ));
        if (record.assignedEngineerId() != null && !record.assignedEngineerId().isBlank()) {
            session.execute(insertByEngineer.bind(
                    record.assignedEngineerId(),
                    monthBucket,
                    record.detectedAt(),
                    record.incidentId(),
                    record.resourceId(),
                    record.incidentType(),
                    record.severity().name(),
                    record.status().name(),
                    record.title()
            ));
        }
    }

    public List<StatusBucketItem> findByStatusAndDate(IncidentStatus status, String bucketDate, int limit) {
        List<StatusBucketItem> items = new ArrayList<>();
        for (Row row : session.execute(selectByStatusBucket.bind(status.name(), bucketDate, limit))) {
            items.add(new StatusBucketItem(
                    row.getString("incident_id"),
                    row.getString("resource_id"),
                    row.getString("incident_type"),
                    Severity.valueOf(row.getString("severity")),
                    IncidentStatus.valueOf(row.getString("status")),
                    row.getString("assigned_engineer_id"),
                    row.getString("title"),
                    row.getInstant("detected_at")
            ));
        }
        return items;
    }

    public List<StatusBucketItem> findByResourceAndMonth(String resourceId, String bucketMonth, int limit) {
        List<StatusBucketItem> items = new ArrayList<>();
        for (Row row : session.execute(selectByResource.bind(resourceId, bucketMonth, limit))) {
            items.add(new StatusBucketItem(
                    row.getString("incident_id"),
                    row.getString("resource_id"),
                    row.getString("incident_type"),
                    Severity.valueOf(row.getString("severity")),
                    IncidentStatus.valueOf(row.getString("status")),
                    null,
                    row.getString("title"),
                    row.getInstant("detected_at")
            ));
        }
        return items;
    }

    public List<QueueEntry> findQueueShardEntries(String shardBucket, int limit) {
        List<QueueEntry> entries = new ArrayList<>();
        for (Row row : session.execute(selectQueueShard.bind(shardBucket, limit))) {
            entries.add(new QueueEntry(
                    row.getString("shard_bucket"),
                    row.getInstant("next_attempt_at"),
                    row.getString("incident_id"),
                    row.getString("state"),
                    row.getString("lease_owner"),
                    row.getInstant("lease_expires_at"),
                    row.getInt("retry_count"),
                    row.getString("last_error"),
                    row.getInstant("created_at")
            ));
        }
        return entries;
    }

    public boolean tryClaimQueueEntry(QueueEntry entry, String workerId, Instant leaseExpiresAt) {
        ResultSet rs = session.execute(claimQueueLwt.bind(
                workerId, leaseExpiresAt, entry.shardBucket(), entry.nextAttemptAt(), entry.incidentId()
        ));
        return rs.wasApplied();
    }

    public boolean tryRemoveClaimedForReschedule(QueueEntry entry) {
        ResultSet rs = session.execute(releaseOrRescheduleQueueLwt.bind(
                entry.shardBucket(), entry.nextAttemptAt(), entry.incidentId(), entry.leaseOwner(), entry.leaseExpiresAt()
        ));
        return rs.wasApplied();
    }

    public void enqueueRetry(String shardBucket, Instant nextAttemptAt, String incidentId, int retryCount, String lastError, Instant createdAt) {
        session.execute(insertQueue.bind(
                shardBucket, nextAttemptAt, incidentId, "PENDING", null, null, retryCount, lastError, createdAt
        ));
    }

    public void deleteQueueEntry(String shardBucket, Instant nextAttemptAt, String incidentId) {
        session.execute(deleteQueueEntry.bind(shardBucket, nextAttemptAt, incidentId));
    }

    public void saveRecommendation(IncidentDetailResponse.RecommendationView view, String incidentId) {
        session.execute(insertRecommendation.bind(
                incidentId,
                view.createdAt(),
                view.analysisId(),
                view.status(),
                view.summary(),
                view.observedFacts(),
                view.possibleCauses(),
                view.recommendationsJson(),
                view.playbookId(),
                view.playbookVersion(),
                view.requiresHumanIntervention(),
                view.modelUsed(),
                view.errorReason()
        ));
    }

    public List<IncidentDetailResponse.RecommendationView> findRecommendations(String incidentId) {
        List<IncidentDetailResponse.RecommendationView> list = new ArrayList<>();
        for (Row row : session.execute(selectRecommendations.bind(incidentId))) {
            list.add(new IncidentDetailResponse.RecommendationView(
                    row.getString("analysis_id"),
                    row.getInstant("created_at"),
                    row.getString("status"),
                    row.getString("summary"),
                    row.getList("observed_facts", String.class),
                    row.getList("possible_causes", String.class),
                    row.getString("recommendations_json"),
                    row.getString("playbook_id"),
                    row.getString("playbook_version"),
                    row.getBoolean("requires_human_intervention"),
                    row.getString("model_used"),
                    row.getString("error_reason")
            ));
        }
        return list;
    }

    private IncidentRecord mapIncident(Row row) {
        return new IncidentRecord(
                row.getString("incident_id"),
                row.getString("fingerprint"),
                row.getString("incident_type"),
                row.getString("resource_id"),
                Severity.valueOf(row.getString("severity")),
                IncidentStatus.valueOf(row.getString("status")),
                row.getString("title"),
                row.getString("summary"),
                row.isNull("observed_value") ? null : row.getDouble("observed_value"),
                row.isNull("threshold") ? null : row.getDouble("threshold"),
                row.getString("unit"),
                row.getString("playbook_id"),
                row.getString("assigned_engineer_id"),
                row.getMap("labels", String.class, String.class),
                row.getMap("annotations", String.class, String.class),
                row.getString("correlation_id"),
                row.getInstant("detected_at"),
                row.getInstant("last_seen_at"),
                row.getInstant("acknowledged_at"),
                row.getInstant("resolved_at"),
                row.getInstant("recovered_at"),
                row.getString("resolution_summary"),
                row.getInstant("updated_at"),
                row.getLong("version")
        );
    }

    public record StatusBucketItem(
            String incidentId,
            String resourceId,
            String incidentType,
            Severity severity,
            IncidentStatus status,
            String assignedEngineerId,
            String title,
            Instant detectedAt
    ) {
    }

    public record QueueEntry(
            String shardBucket,
            Instant nextAttemptAt,
            String incidentId,
            String state,
            String leaseOwner,
            Instant leaseExpiresAt,
            int retryCount,
            String lastError,
            Instant createdAt
    ) {
    }
}
