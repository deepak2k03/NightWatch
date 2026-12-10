package com.nightwatch.scheduler;

import com.nightwatch.audit.AuditService;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.IncidentStatus;
import com.nightwatch.incident.IncidentStore;
import com.nightwatch.incident.dto.IncidentRecord;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.time.LocalDate;
import java.time.ZoneOffset;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Component
public class StaleLeaseRecoveryScheduler {

    private static final Logger log = LoggerFactory.getLogger(StaleLeaseRecoveryScheduler.class);

    private final IncidentStore store;
    private final AuditService auditService;
    private final NightWatchProperties properties;

    public StaleLeaseRecoveryScheduler(
            IncidentStore store,
            AuditService auditService,
            NightWatchProperties properties
    ) {
        this.store = store;
        this.auditService = auditService;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${nightwatch.processing.lease-sweep-interval-ms:15000}")
    public void recoverExpiredLeases() {
        Instant now = Instant.now();
        int shards = Math.max(1, properties.getProcessing().getShardCount());
        int maxRetries = properties.getProcessing().getMaxRetries();

        for (int i = 0; i < shards; i++) {
            String shardBucket = "shard-" + i;
            List<IncidentStore.QueueEntry> entries = store.findQueueShardEntries(shardBucket, 100);
            for (IncidentStore.QueueEntry entry : entries) {
                if (!"CLAIMED".equals(entry.state()) || entry.leaseExpiresAt() == null || !entry.leaseExpiresAt().isBefore(now)) {
                    continue;
                }
                if (!store.tryRemoveClaimedForReschedule(entry)) {
                    continue;
                }
                Optional<IncidentRecord> opt = store.findById(entry.incidentId());
                if (opt.isEmpty() || opt.get().status().isTerminal()) {
                    continue;
                }
                IncidentRecord current = opt.get();
                if (current.status() != IncidentStatus.ANALYZING) {
                    continue;
                }
                int nextRetry = entry.retryCount() + 1;
                if (nextRetry < maxRetries) {
                    store.enqueueRetry(shardBucket, now.plusSeconds(5), entry.incidentId(), nextRetry,
                            "Recovered expired lease from " + entry.leaseOwner(), entry.createdAt());
                    store.transitionIncidentLwt(current, IncidentStatus.NEW,
                            current.acknowledgedAt(), current.resolvedAt(), current.recoveredAt(), current.resolutionSummary());
                    auditService.recordEvent(entry.incidentId(), "STALE_LEASE_RECOVERED", "lease-sweeper",
                            IncidentStatus.ANALYZING.name(), IncidentStatus.NEW.name(),
                            "Expired lease held by " + entry.leaseOwner() + " recovered (retry " + nextRetry + ")");
                } else {
                    store.transitionIncidentLwt(current, IncidentStatus.ESCALATED,
                            current.acknowledgedAt(), current.resolvedAt(), current.recoveredAt(), current.resolutionSummary());
                    auditService.recordEvent(entry.incidentId(), "STALE_LEASE_ESCALATED", "lease-sweeper",
                            IncidentStatus.ANALYZING.name(), IncidentStatus.ESCALATED.name(),
                            "Expired lease exceeded max retries (" + maxRetries + ")");
                }
                log.warn("Recovered stale lease for incidentId={} previousOwner={}", entry.incidentId(), entry.leaseOwner());
            }
        }
    }

    @Scheduled(fixedDelayString = "${nightwatch.processing.reconciliation-interval-ms:60000}")
    public void reconcileRecentProjections() {
        String today = LocalDate.now(ZoneOffset.UTC).toString();
        List<AuditService.AuditLogDto> recentLogs = auditService.getAuditLogsForDay(today, 100);
        Set<String> seenIncidentIds = new HashSet<>();
        for (AuditService.AuditLogDto entry : recentLogs) {
            String incidentId = entry.incidentId();
            if (incidentId == null || !incidentId.startsWith("INC-") || !seenIncidentIds.add(incidentId)) {
                continue;
            }
            store.findById(incidentId).ifPresent(inc -> store.syncProjectionsForIncident(inc, null));
        }
    }
}
