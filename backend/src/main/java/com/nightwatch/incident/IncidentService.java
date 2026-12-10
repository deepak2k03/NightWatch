package com.nightwatch.incident;

import com.nightwatch.audit.AuditService;
import com.nightwatch.common.CorrelationIdFilter;
import com.nightwatch.common.InvalidStateTransitionException;
import com.nightwatch.common.PageResponse;
import com.nightwatch.common.ResourceNotFoundException;
import com.nightwatch.common.Severity;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.dto.IncidentDetailResponse;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.incident.dto.IncidentSummaryResponse;
import com.nightwatch.incident.dto.NormalizedAlertCommand;
import com.nightwatch.notification.NotificationStore;
import com.nightwatch.resource.ResourceService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.stereotype.Service;

import java.time.Instant;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

@Service
public class IncidentService {

    private static final Logger log = LoggerFactory.getLogger(IncidentService.class);
    private static final DateTimeFormatter DAY_FMT = DateTimeFormatter.ISO_LOCAL_DATE.withZone(ZoneOffset.UTC);
    private static final DateTimeFormatter MONTH_FMT = DateTimeFormatter.ofPattern("yyyy-MM").withZone(ZoneOffset.UTC);

    private final IncidentStore store;
    private final IncidentStateMachine stateMachine;
    private final AuditService auditService;
    private final ResourceService resourceService;
    private final NotificationStore notificationStore;
    private final NightWatchProperties properties;

    public IncidentService(
            IncidentStore store,
            IncidentStateMachine stateMachine,
            AuditService auditService,
            ResourceService resourceService,
            NotificationStore notificationStore,
            NightWatchProperties properties
    ) {
        this.store = store;
        this.stateMachine = stateMachine;
        this.auditService = auditService;
        this.resourceService = resourceService;
        this.notificationStore = notificationStore;
        this.properties = properties;
    }

    public IngestionOutcome ingestNormalizedAlert(NormalizedAlertCommand cmd) {
        if ("resolved".equalsIgnoreCase(cmd.status())) {
            return handleResolvedAlert(cmd);
        }
        return handleFiringAlert(cmd);
    }

    private IngestionOutcome handleFiringAlert(NormalizedAlertCommand cmd) {
        Instant now = Instant.now();
        Instant detectedAt = cmd.startsAt() != null ? cmd.startsAt() : now;
        String candidateId = "INC-" + DAY_FMT.format(detectedAt).replace("-", "") + "-"
                + UUID.randomUUID().toString().substring(0, 8).toUpperCase();

        boolean claimed = store.tryClaimActiveFingerprint(
                cmd.fingerprint(), candidateId, cmd.resourceId(), cmd.incidentType(), detectedAt
        );
        if (!claimed) {
            Optional<String> existingId = store.findActiveIncidentIdByFingerprint(cmd.fingerprint());
            if (existingId.isPresent()) {
                store.updateLastSeenAt(existingId.get(), now);
                auditService.recordEvent(
                        existingId.get(),
                        "DUPLICATE_ALERT_SUPPRESSED",
                        "alertmanager-webhook",
                        null,
                        null,
                        "Suppressed duplicate firing alert for fingerprint=" + cmd.fingerprint()
                );
                return new IngestionOutcome(false, existingId.get());
            }
            // Rare race: active row removed between LWT check and lookup; retry once
            claimed = store.tryClaimActiveFingerprint(
                    cmd.fingerprint(), candidateId, cmd.resourceId(), cmd.incidentType(), detectedAt
            );
            if (!claimed) {
                return new IngestionOutcome(false, null);
            }
        }

        int shard = Math.abs(candidateId.hashCode()) % Math.max(1, properties.getProcessing().getShardCount());
        String shardBucket = "shard-" + shard;
        String correlationId = MDC.get(CorrelationIdFilter.MDC_KEY);
        String assignedEngineerId = resourceService.findPrimaryOwnerId(cmd.resourceId()).orElse(null);
        IncidentRecord record = new IncidentRecord(
                candidateId,
                cmd.fingerprint(),
                cmd.incidentType(),
                cmd.resourceId(),
                cmd.severity(),
                IncidentStatus.NEW,
                cmd.title(),
                cmd.summary(),
                cmd.observedValue(),
                cmd.threshold(),
                cmd.unit(),
                cmd.playbookId(),
                assignedEngineerId,
                cmd.labels(),
                cmd.annotations(),
                correlationId == null ? "" : correlationId,
                detectedAt,
                detectedAt,
                null,
                null,
                null,
                null,
                now,
                1L
        );
        store.insertNewIncident(record, shardBucket);
        auditService.recordEvent(
                candidateId,
                "INCIDENT_CREATED",
                "alertmanager-webhook",
                null,
                IncidentStatus.NEW.name(),
                "Created incident from Alertmanager webhook for resource=" + cmd.resourceId()
        );
        log.info("Created incidentId={} type={} resource={} severity={}",
                candidateId, cmd.incidentType(), cmd.resourceId(), cmd.severity());
        return new IngestionOutcome(true, candidateId);
    }

    private IngestionOutcome handleResolvedAlert(NormalizedAlertCommand cmd) {
        Optional<String> activeId = store.findActiveIncidentIdByFingerprint(cmd.fingerprint());
        if (activeId.isEmpty()) {
            auditService.recordEvent(
                    "UNMATCHED-" + cmd.fingerprint(),
                    "ORPHAN_RECOVERY_IGNORED",
                    "alertmanager-webhook",
                    null,
                    null,
                    "Received resolved webhook with no open incident for fingerprint=" + cmd.fingerprint()
            );
            return new IngestionOutcome(false, null);
        }

        String incidentId = activeId.get();
        Instant recoveredAt = cmd.endsAt() != null ? cmd.endsAt() : Instant.now();
        for (int attempt = 0; attempt < 3; attempt++) {
            Optional<IncidentRecord> opt = store.findById(incidentId);
            if (opt.isEmpty() || opt.get().status().isTerminal()) {
                return new IngestionOutcome(false, incidentId);
            }
            IncidentRecord current = opt.get();
            IncidentStatus target = (current.status() == IncidentStatus.ACKNOWLEDGED)
                    ? IncidentStatus.RESOLVED
                    : IncidentStatus.AUTO_CLOSED;
            if (!stateMachine.isTransitionAllowed(current.status(), target)) {
                return new IngestionOutcome(false, incidentId);
            }
            Instant resolvedAt = (target == IncidentStatus.RESOLVED) ? recoveredAt : current.resolvedAt();
            String resSummary = (target == IncidentStatus.RESOLVED)
                    ? "Infrastructure recovery confirmed by Alertmanager."
                    : current.resolutionSummary();
            boolean applied = store.transitionIncidentLwt(
                    current, target, current.acknowledgedAt(), resolvedAt, recoveredAt, resSummary
            );
            if (applied) {
                auditService.recordEvent(
                        incidentId,
                        target == IncidentStatus.AUTO_CLOSED ? "INCIDENT_AUTO_CLOSED" : "INCIDENT_RESOLVED_BY_ALERT",
                        "alertmanager-webhook",
                        current.status().name(),
                        target.name(),
                        "Alertmanager confirmed recovery at " + recoveredAt
                );
                return new IngestionOutcome(false, incidentId);
            }
        }
        return new IngestionOutcome(false, incidentId);
    }

    public IncidentDetailResponse getIncidentDetail(String incidentId) {
        IncidentRecord record = store.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found: " + incidentId));
        var recommendations = store.findRecommendations(incidentId);
        var timeline = auditService.getEventsForIncident(incidentId);
        var notifications = notificationStore.findByIncident(incidentId);
        return new IncidentDetailResponse(record, recommendations, timeline, notifications);
    }

    public IncidentRecord getIncidentRecord(String incidentId) {
        return store.findById(incidentId)
                .orElseThrow(() -> new ResourceNotFoundException("Incident not found: " + incidentId));
    }

    public List<IncidentStore.StatusBucketItem> getRecentIncidentsForResource(String resourceId, int limit) {
        int safeLimit = Math.min(Math.max(limit, 1), 20);
        String currentMonth = MONTH_FMT.format(Instant.now());
        List<IncidentStore.StatusBucketItem> items = new ArrayList<>(
                store.findByResourceAndMonth(resourceId, currentMonth, safeLimit)
        );
        if (items.size() < safeLimit) {
            String prevMonth = YearMonth.now(ZoneOffset.UTC).minusMonths(1).toString();
            items.addAll(store.findByResourceAndMonth(resourceId, prevMonth, safeLimit - items.size()));
        }
        return items;
    }

    public PageResponse<IncidentStore.StatusBucketItem> listIncidents(
            IncidentStatus status,
            Severity severity,
            String resourceId,
            String assignedTo,
            String search,
            int page,
            int size
    ) {
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        List<IncidentStore.StatusBucketItem> collected = new ArrayList<>();

        if (resourceId != null && !resourceId.isBlank()) {
            String month = MONTH_FMT.format(Instant.now());
            collected.addAll(store.findByResourceAndMonth(resourceId.trim(), month, 100));
        } else {
            List<IncidentStatus> statuses = (status != null)
                    ? List.of(status)
                    : List.of(IncidentStatus.values());
            LocalDate today = LocalDate.now(ZoneOffset.UTC);
            List<String> buckets = List.of(today.toString(), today.minusDays(1).toString());
            for (IncidentStatus s : statuses) {
                for (String bucket : buckets) {
                    collected.addAll(store.findByStatusAndDate(s, bucket, 50));
                }
            }
        }

        List<IncidentStore.StatusBucketItem> filtered = collected.stream()
                .filter(i -> status == null || i.status() == status)
                .filter(i -> severity == null || i.severity() == severity)
                .filter(i -> assignedTo == null || assignedTo.isBlank()
                        || assignedTo.equals(i.assignedEngineerId()))
                .filter(i -> search == null || search.isBlank()
                        || (i.title() != null && i.title().toLowerCase().contains(search.toLowerCase()))
                        || i.incidentId().toLowerCase().contains(search.toLowerCase())
                        || i.resourceId().toLowerCase().contains(search.toLowerCase()))
                .sorted(Comparator.comparing(IncidentStore.StatusBucketItem::detectedAt).reversed())
                .toList();

        int total = filtered.size();
        int from = Math.min(safePage * safeSize, total);
        int to = Math.min(from + safeSize, total);
        int totalPages = total == 0 ? 0 : (int) Math.ceil((double) total / safeSize);
        return new PageResponse<>(filtered.subList(from, to), safePage, safeSize, total, totalPages);
    }

    public IncidentSummaryResponse getSummary() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        Map<String, Long> byStatus = new LinkedHashMap<>();
        long totalOpen = 0;
        long criticalOpen = 0;
        long analyzing = 0;
        long awaiting = 0;
        long escalated = 0;
        long resolvedToday = 0;
        long autoClosedToday = 0;

        for (IncidentStatus s : IncidentStatus.values()) {
            List<IncidentStore.StatusBucketItem> items = store.findByStatusAndDate(s, today, 100);
            long count = items.size();
            byStatus.put(s.name(), count);
            if (!s.isTerminal()) {
                totalOpen += count;
                criticalOpen += items.stream().filter(i -> i.severity() == Severity.CRITICAL).count();
            }
            if (s == IncidentStatus.ANALYZING) analyzing = count;
            if (s == IncidentStatus.AWAITING_ENGINEER) awaiting = count;
            if (s == IncidentStatus.ESCALATED) escalated = count;
            if (s == IncidentStatus.RESOLVED) resolvedToday = count;
            if (s == IncidentStatus.AUTO_CLOSED) autoClosedToday = count;
        }
        return new IncidentSummaryResponse(
                totalOpen, criticalOpen, analyzing, awaiting, escalated, resolvedToday, autoClosedToday, byStatus
        );
    }

    public IncidentRecord acknowledge(String incidentId, String actor, String note) {
        IncidentRecord current = getIncidentRecord(incidentId);
        stateMachine.assertTransitionAllowed(current.status(), IncidentStatus.ACKNOWLEDGED);
        Instant now = Instant.now();
        boolean applied = store.transitionIncidentLwt(
                current, IncidentStatus.ACKNOWLEDGED, now, current.resolvedAt(), current.recoveredAt(), current.resolutionSummary()
        );
        if (!applied) {
            throw new InvalidStateTransitionException("Concurrent update modified incident " + incidentId);
        }
        auditService.recordEvent(
                incidentId,
                "INCIDENT_ACKNOWLEDGED",
                actor,
                current.status().name(),
                IncidentStatus.ACKNOWLEDGED.name(),
                note == null || note.isBlank() ? "Incident acknowledged." : note
        );
        return getIncidentRecord(incidentId);
    }

    public IncidentRecord resolve(String incidentId, String actor, String resolutionSummary) {
        IncidentRecord current = getIncidentRecord(incidentId);
        stateMachine.assertTransitionAllowed(current.status(), IncidentStatus.RESOLVED);
        Instant now = Instant.now();
        boolean applied = store.transitionIncidentLwt(
                current, IncidentStatus.RESOLVED, current.acknowledgedAt(), now, current.recoveredAt(), resolutionSummary
        );
        if (!applied) {
            throw new InvalidStateTransitionException("Concurrent update modified incident " + incidentId);
        }
        auditService.recordEvent(
                incidentId,
                "INCIDENT_RESOLVED",
                actor,
                current.status().name(),
                IncidentStatus.RESOLVED.name(),
                resolutionSummary
        );
        return getIncidentRecord(incidentId);
    }

    public record IngestionOutcome(boolean created, String incidentId) {
    }
}
