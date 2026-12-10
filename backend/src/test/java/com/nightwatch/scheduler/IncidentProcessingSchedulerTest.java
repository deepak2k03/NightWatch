package com.nightwatch.scheduler;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.nightwatch.audit.AuditService;
import com.nightwatch.common.Severity;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.IncidentStatus;
import com.nightwatch.incident.IncidentStore;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.integration.ai.AiAnalysisClient;
import com.nightwatch.integration.ai.AiAnalysisUnavailableException;
import com.nightwatch.notification.NotificationService;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.Map;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class IncidentProcessingSchedulerTest {

    @Mock
    private IncidentStore store;
    @Mock
    private AuditService auditService;
    @Mock
    private AiAnalysisClient aiAnalysisClient;
    @Mock
    private NotificationService notificationService;

    @Test
    void schedulesRetryWhenAiServiceIsUnavailableBeforeMaxRetries() {
        var props = new NightWatchProperties();
        props.getProcessing().setMaxRetries(3);
        var scheduler = new IncidentProcessingScheduler(
                store, auditService, aiAnalysisClient, notificationService, new ObjectMapper(), props
        );

        Instant now = Instant.now();
        var entry = new IncidentStore.QueueEntry("shard-0", now, "INC-100", "PENDING", null, null, 0, null, now);
        var newRecord = sampleRecord("INC-100", IncidentStatus.NEW, 1L);
        var analyzingRecord = sampleRecord("INC-100", IncidentStatus.ANALYZING, 2L);

        when(store.tryClaimQueueEntry(eq(entry), any(), any())).thenReturn(true);
        when(store.findById("INC-100")).thenReturn(Optional.of(newRecord), Optional.of(analyzingRecord), Optional.of(analyzingRecord));
        when(store.transitionIncidentLwt(eq(newRecord), eq(IncidentStatus.ANALYZING), any(), any(), any(), any())).thenReturn(true);
        when(aiAnalysisClient.analyze(any(), any())).thenThrow(new AiAnalysisUnavailableException("ai-service offline"));
        when(store.tryRemoveClaimedForReschedule(any())).thenReturn(true);

        boolean processed = scheduler.processQueueEntry(entry);
        assertTrue(processed);
        verify(store).enqueueRetry(eq("shard-0"), any(), eq("INC-100"), eq(1), eq("ai-service offline"), eq(now));
        verify(store).transitionIncidentLwt(eq(analyzingRecord), eq(IncidentStatus.NEW), any(), any(), any(), any());
    }

    @Test
    void escalatesAndDispatchesFallbackNotificationWhenMaxRetriesExhausted() {
        var props = new NightWatchProperties();
        props.getProcessing().setMaxRetries(3);
        var scheduler = new IncidentProcessingScheduler(
                store, auditService, aiAnalysisClient, notificationService, new ObjectMapper(), props
        );

        Instant now = Instant.now();
        var entry = new IncidentStore.QueueEntry("shard-0", now, "INC-101", "PENDING", null, null, 2, null, now);
        var newRecord = sampleRecord("INC-101", IncidentStatus.NEW, 1L);
        var analyzingRecord = sampleRecord("INC-101", IncidentStatus.ANALYZING, 2L);

        when(store.tryClaimQueueEntry(eq(entry), any(), any())).thenReturn(true);
        when(store.findById("INC-101")).thenReturn(Optional.of(newRecord), Optional.of(analyzingRecord), Optional.of(analyzingRecord));
        when(store.transitionIncidentLwt(eq(newRecord), eq(IncidentStatus.ANALYZING), any(), any(), any(), any())).thenReturn(true);
        when(aiAnalysisClient.analyze(any(), any())).thenThrow(new AiAnalysisUnavailableException("ollama timeout"));

        scheduler.processQueueEntry(entry);
        verify(store).transitionIncidentLwt(eq(analyzingRecord), eq(IncidentStatus.ESCALATED), any(), any(), any(), any());
        verify(store).deleteQueueEntry("shard-0", now, "INC-101");
        verify(notificationService).notifyIncident(eq(analyzingRecord), eq("AI_EXHAUSTED_FALLBACK"), any(), eq("high_cpu"));
    }

    private IncidentRecord sampleRecord(String id, IncidentStatus status, long version) {
        Instant now = Instant.now();
        return new IncidentRecord(
                id, "fp-" + id, "HIGH_CPU", "linux-vm-01", Severity.CRITICAL,
                status, "High CPU", "CPU > 85%", 95.0, 85.0, "percent",
                "high_cpu", null, Map.of(), Map.of(), "corr-1",
                now, now, null, null, null, null, now, version
        );
    }
}
