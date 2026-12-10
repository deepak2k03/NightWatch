package com.nightwatch.scheduler;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.nightwatch.audit.AuditService;
import com.nightwatch.common.CorrelationIdFilter;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.IncidentStatus;
import com.nightwatch.incident.IncidentStore;
import com.nightwatch.incident.dto.IncidentDetailResponse;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.integration.ai.AiAnalysisClient;
import com.nightwatch.integration.ai.AiAnalyzeRequest;
import com.nightwatch.integration.ai.AiAnalyzeResponse;
import com.nightwatch.notification.NotificationService;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.slf4j.MDC;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.time.Instant;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Component
public class IncidentProcessingScheduler {

    private static final Logger log = LoggerFactory.getLogger(IncidentProcessingScheduler.class);

    private final IncidentStore store;
    private final AuditService auditService;
    private final AiAnalysisClient aiAnalysisClient;
    private final NotificationService notificationService;
    private final ObjectMapper objectMapper;
    private final NightWatchProperties properties;
    private final String workerId = "worker-" + UUID.randomUUID().toString().substring(0, 8);

    public IncidentProcessingScheduler(
            IncidentStore store,
            AuditService auditService,
            AiAnalysisClient aiAnalysisClient,
            NotificationService notificationService,
            ObjectMapper objectMapper,
            NightWatchProperties properties
    ) {
        this.store = store;
        this.auditService = auditService;
        this.aiAnalysisClient = aiAnalysisClient;
        this.notificationService = notificationService;
        this.objectMapper = objectMapper;
        this.properties = properties;
    }

    @Scheduled(fixedDelayString = "${nightwatch.processing.poll-interval-ms:3000}")
    public void pollAndProcessPendingIncidents() {
        int shards = Math.max(1, properties.getProcessing().getShardCount());
        int batchSize = Math.max(1, properties.getProcessing().getBatchSize());
        Instant now = Instant.now();

        for (int i = 0; i < shards; i++) {
            String shardBucket = "shard-" + i;
            List<IncidentStore.QueueEntry> entries = store.findQueueShardEntries(shardBucket, batchSize);
            for (IncidentStore.QueueEntry entry : entries) {
                if (!"PENDING".equals(entry.state()) || entry.nextAttemptAt().isAfter(now)) {
                    continue;
                }
                processQueueEntry(entry);
            }
        }
    }

    public boolean processQueueEntry(IncidentStore.QueueEntry entry) {
        Instant leaseExpiresAt = Instant.now().plusSeconds(properties.getProcessing().getLeaseDurationSeconds());
        boolean claimed = store.tryClaimQueueEntry(entry, workerId, leaseExpiresAt);
        if (!claimed) {
            return false;
        }

        IncidentStore.QueueEntry claimedEntry = new IncidentStore.QueueEntry(
                entry.shardBucket(), entry.nextAttemptAt(), entry.incidentId(),
                "CLAIMED", workerId, leaseExpiresAt, entry.retryCount(), entry.lastError(), entry.createdAt()
        );

        Optional<IncidentRecord> opt = store.findById(entry.incidentId());
        if (opt.isEmpty() || opt.get().status().isTerminal()) {
            store.deleteQueueEntry(entry.shardBucket(), entry.nextAttemptAt(), entry.incidentId());
            return true;
        }

        IncidentRecord current = opt.get();
        if (current.status() != IncidentStatus.NEW) {
            store.deleteQueueEntry(entry.shardBucket(), entry.nextAttemptAt(), entry.incidentId());
            return true;
        }

        String correlationId = current.correlationId() == null || current.correlationId().isBlank()
                ? UUID.randomUUID().toString()
                : current.correlationId();
        MDC.put(CorrelationIdFilter.MDC_KEY, correlationId);
        try {
            boolean transitioned = store.transitionIncidentLwt(
                    current, IncidentStatus.ANALYZING,
                    current.acknowledgedAt(), current.resolvedAt(), current.recoveredAt(), current.resolutionSummary()
            );
            if (!transitioned) {
                store.deleteQueueEntry(entry.shardBucket(), entry.nextAttemptAt(), entry.incidentId());
                return true;
            }
            auditService.recordEvent(
                    current.incidentId(), "INCIDENT_ANALYSIS_STARTED", workerId,
                    IncidentStatus.NEW.name(), IncidentStatus.ANALYZING.name(),
                    "Lease acquired until " + leaseExpiresAt
            );

            IncidentRecord analyzingRecord = store.findById(current.incidentId()).orElse(current);
            invokeAiAndFinalize(analyzingRecord, claimedEntry, correlationId);
            return true;
        } finally {
            MDC.remove(CorrelationIdFilter.MDC_KEY);
        }
    }

    private void invokeAiAndFinalize(
            IncidentRecord analyzingRecord,
            IncidentStore.QueueEntry claimedEntry,
            String correlationId
    ) {
        String analysisId = "ANALYSIS-" + UUID.randomUUID().toString().substring(0, 8).toUpperCase();
        AiAnalyzeRequest request = new AiAnalyzeRequest(
                analyzingRecord.incidentId(),
                analysisId,
                analyzingRecord.incidentType(),
                analyzingRecord.resourceId(),
                analyzingRecord.severity().name(),
                analyzingRecord.observedValue(),
                analyzingRecord.threshold(),
                analyzingRecord.unit(),
                analyzingRecord.playbookId(),
                analyzingRecord.summary(),
                analyzingRecord.detectedAt()
        );

        try {
            AiAnalyzeResponse response = aiAnalysisClient.analyze(request, correlationId);
            // Re-read to verify incident did not AUTO_CLOSE while AI was running
            Optional<IncidentRecord> latestOpt = store.findById(analyzingRecord.incidentId());
            if (latestOpt.isEmpty() || latestOpt.get().status() != IncidentStatus.ANALYZING) {
                store.deleteQueueEntry(claimedEntry.shardBucket(), claimedEntry.nextAttemptAt(), claimedEntry.incidentId());
                return;
            }
            IncidentRecord latest = latestOpt.get();
            store.saveRecommendation(toRecommendationView(response), latest.incidentId());

            if ("ANALYSIS_ESCALATED".equalsIgnoreCase(response.status())) {
                store.transitionIncidentLwt(
                        latest, IncidentStatus.ESCALATED,
                        latest.acknowledgedAt(), latest.resolvedAt(), latest.recoveredAt(), latest.resolutionSummary()
                );
                auditService.recordEvent(
                        latest.incidentId(), "AI_ANALYSIS_ESCALATED", workerId,
                        IncidentStatus.ANALYZING.name(), IncidentStatus.ESCALATED.name(),
                        response.error_reason() == null ? "AI service escalated analysis." : response.error_reason()
                );
                notificationService.notifyIncident(
                        latest,
                        "ESCALATED",
                        extractRecommendationActions(response),
                        response.playbook_id() + " v" + response.playbook_version()
                );
            } else {
                store.transitionIncidentLwt(
                        latest, IncidentStatus.RECOMMENDATION_READY,
                        latest.acknowledgedAt(), latest.resolvedAt(), latest.recoveredAt(), latest.resolutionSummary()
                );
                auditService.recordEvent(
                        latest.incidentId(), "AI_RECOMMENDATION_READY", workerId,
                        IncidentStatus.ANALYZING.name(), IncidentStatus.RECOMMENDATION_READY.name(),
                        "Generated recommendations using playbook " + response.playbook_id() + " v" + response.playbook_version()
                );
                IncidentRecord readyRecord = store.findById(latest.incidentId()).orElse(latest);
                if (readyRecord.status() == IncidentStatus.RECOMMENDATION_READY) {
                    notificationService.notifyIncident(
                            readyRecord,
                            "RECOMMENDATION_READY",
                            extractRecommendationActions(response),
                            response.playbook_id() + " v" + response.playbook_version()
                    );
                    store.transitionIncidentLwt(
                            readyRecord, IncidentStatus.AWAITING_ENGINEER,
                            readyRecord.acknowledgedAt(), readyRecord.resolvedAt(), readyRecord.recoveredAt(), readyRecord.resolutionSummary()
                    );
                    auditService.recordEvent(
                            readyRecord.incidentId(), "AWAITING_ENGINEER_ACTION", workerId,
                            IncidentStatus.RECOMMENDATION_READY.name(), IncidentStatus.AWAITING_ENGINEER.name(),
                            "Dispatched engineer notifications and awaiting engineer action."
                    );
                }
            }
            store.deleteQueueEntry(claimedEntry.shardBucket(), claimedEntry.nextAttemptAt(), claimedEntry.incidentId());
        } catch (RuntimeException ex) {
            handleAiFailure(analyzingRecord.incidentId(), claimedEntry, ex.getMessage());
        }
    }

    private void handleAiFailure(String incidentId, IncidentStore.QueueEntry claimedEntry, String reason) {
        int nextRetry = claimedEntry.retryCount() + 1;
        int maxRetries = properties.getProcessing().getMaxRetries();
        Optional<IncidentRecord> latestOpt = store.findById(incidentId);
        if (latestOpt.isEmpty() || latestOpt.get().status() != IncidentStatus.ANALYZING) {
            store.deleteQueueEntry(claimedEntry.shardBucket(), claimedEntry.nextAttemptAt(), claimedEntry.incidentId());
            return;
        }
        IncidentRecord latest = latestOpt.get();

        if (nextRetry < maxRetries) {
            long delaySeconds = Math.min(300L, 15L * (1L << (nextRetry - 1)));
            Instant nextAttemptAt = Instant.now().plusSeconds(delaySeconds);
            if (store.tryRemoveClaimedForReschedule(claimedEntry)) {
                store.enqueueRetry(
                        claimedEntry.shardBucket(), nextAttemptAt, incidentId, nextRetry, reason, claimedEntry.createdAt()
                );
                store.transitionIncidentLwt(
                        latest, IncidentStatus.NEW,
                        latest.acknowledgedAt(), latest.resolvedAt(), latest.recoveredAt(), latest.resolutionSummary()
                );
                auditService.recordEvent(
                        incidentId, "AI_RETRY_SCHEDULED", workerId,
                        IncidentStatus.ANALYZING.name(), IncidentStatus.NEW.name(),
                        "AI analysis unavailable (attempt " + nextRetry + "/" + maxRetries + "): " + reason
                );
            }
        } else {
            store.transitionIncidentLwt(
                    latest, IncidentStatus.ESCALATED,
                    latest.acknowledgedAt(), latest.resolvedAt(), latest.recoveredAt(), latest.resolutionSummary()
            );
            store.deleteQueueEntry(claimedEntry.shardBucket(), claimedEntry.nextAttemptAt(), claimedEntry.incidentId());
            auditService.recordEvent(
                    incidentId, "AI_ANALYSIS_EXHAUSTED_ESCALATED", workerId,
                    IncidentStatus.ANALYZING.name(), IncidentStatus.ESCALATED.name(),
                    "Max retries reached (" + maxRetries + "). Fallback playbook=" + latest.playbookId() + ". Reason=" + reason
            );
            notificationService.notifyIncident(
                    latest,
                    "AI_EXHAUSTED_FALLBACK",
                    List.of("AI analysis unavailable (" + reason + "). Follow predefined playbook '" + latest.playbookId() + "'."),
                    latest.playbookId()
            );
            log.warn("Escalated incidentId={} after {} failed AI attempts; fallback playbook={}",
                    incidentId, maxRetries, latest.playbookId());
        }
    }

    private List<String> extractRecommendationActions(AiAnalyzeResponse resp) {
        if (resp.recommendations() == null) {
            return List.of();
        }
        return resp.recommendations().stream()
                .map(s -> s.step() + ". [" + s.risk() + "] " + s.action())
                .toList();
    }

    private IncidentDetailResponse.RecommendationView toRecommendationView(AiAnalyzeResponse resp) {
        String recsJson = "[]";
        try {
            recsJson = objectMapper.writeValueAsString(resp.recommendations() == null ? List.of() : resp.recommendations());
        } catch (JsonProcessingException ignored) {
        }
        return new IncidentDetailResponse.RecommendationView(
                resp.analysis_id(),
                Instant.now(),
                resp.status(),
                resp.summary(),
                resp.observed_facts() == null ? List.of() : resp.observed_facts(),
                resp.possible_causes() == null ? List.of() : resp.possible_causes(),
                recsJson,
                resp.playbook_id(),
                resp.playbook_version(),
                resp.requires_human_intervention(),
                resp.model_used(),
                resp.error_reason()
        );
    }
}
