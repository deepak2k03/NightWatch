package com.nightwatch.incident;

import com.datastax.oss.driver.api.core.CqlSession;
import com.nightwatch.audit.AuditService;
import com.nightwatch.collector.AlertNormalizationService;
import com.nightwatch.collector.AlertmanagerWebhookRequest;
import com.nightwatch.collector.AlertmanagerWebhookService;
import com.nightwatch.common.Role;
import com.nightwatch.config.CassandraMigrationRunner;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.notification.LoggingNotificationProvider;
import com.nightwatch.notification.NotificationService;
import com.nightwatch.notification.NotificationStore;
import com.nightwatch.resource.ResourceService;
import com.nightwatch.resource.ResourceStore;
import com.nightwatch.resource.dto.UpsertResourceRequest;
import com.nightwatch.scheduler.StaleLeaseRecoveryScheduler;
import com.nightwatch.user.UserService;
import com.nightwatch.user.UserStore;
import com.nightwatch.user.dto.CreateUserRequest;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.testcontainers.cassandra.CassandraContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import java.net.InetSocketAddress;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Testcontainers
class CassandraIncidentIntegrationTest {

    @Container
    static final CassandraContainer CASSANDRA = new CassandraContainer("cassandra:5.0.2");

    private static CqlSession session;
    private static IncidentStore store;
    private static AuditService auditService;
    private static UserService userService;
    private static ResourceService resourceService;
    private static NotificationStore notificationStore;
    private static NotificationService notificationService;
    private static IncidentService incidentService;
    private static AlertmanagerWebhookService webhookService;
    private static NightWatchProperties properties;

    @BeforeAll
    static void setupCassandra() {
        InetSocketAddress contactPoint = CASSANDRA.getContactPoint();
        String dc = CASSANDRA.getLocalDatacenter();

        try (CqlSession bootstrap = CqlSession.builder()
                .addContactPoint(contactPoint)
                .withLocalDatacenter(dc)
                .build()) {
            var runner = new CassandraMigrationRunner("classpath:db/migration/");
            runner.runMigrations(bootstrap, "nightwatch", 1);
            runner.runMigrations(bootstrap, "nightwatch", 1);
        }

        session = CqlSession.builder()
                .addContactPoint(contactPoint)
                .withLocalDatacenter(dc)
                .withKeyspace("nightwatch")
                .build();

        properties = new NightWatchProperties();
        store = new IncidentStore(session);
        auditService = new AuditService(session);
        userService = new UserService(new UserStore(session), new BCryptPasswordEncoder(4), auditService);
        resourceService = new ResourceService(new ResourceStore(session), userService, auditService);
        notificationStore = new NotificationStore(session);
        notificationService = new NotificationService(
                List.of(new LoggingNotificationProvider()), notificationStore, userService, auditService, properties
        );
        incidentService = new IncidentService(
                store, new IncidentStateMachine(), auditService, resourceService, notificationStore, properties
        );
        webhookService = new AlertmanagerWebhookService(new AlertNormalizationService(), incidentService);
    }

    @AfterAll
    static void tearDown() {
        if (session != null) {
            session.close();
        }
    }

    @Test
    void deduplicatesRepeatedAlertAndCreatesNewIncidentAfterResolution() {
        var firing = webhook("firing", "fp-dedup-1", "HighCpuUtilization", "linux-vm-01");
        var first = webhookService.process(firing);
        var duplicate = webhookService.process(firing);

        assertEquals(1, first.createdIncidents());
        assertEquals(0, duplicate.createdIncidents());
        assertEquals(1, duplicate.updatedIncidents());

        String firstId = store.findActiveIncidentIdByFingerprint("fp-dedup-1").orElseThrow();
        var events = auditService.getEventsForIncident(firstId);
        assertTrue(events.stream().anyMatch(e -> "DUPLICATE_ALERT_SUPPRESSED".equals(e.eventType())));

        webhookService.process(webhook("resolved", "fp-dedup-1", "HighCpuUtilization", "linux-vm-01"));
        IncidentRecord closed = store.findById(firstId).orElseThrow();
        assertEquals(IncidentStatus.AUTO_CLOSED, closed.status());

        var reopened = webhookService.process(firing);
        assertEquals(1, reopened.createdIncidents());
        String secondId = store.findActiveIncidentIdByFingerprint("fp-dedup-1").orElseThrow();
        assertNotEquals(firstId, secondId);
    }

    @Test
    void handlesMultipleAlertsAndOutOfOrderRecoveryDuringAnalyzing() {
        var batch = new AlertmanagerWebhookRequest(
                "4", "group", "firing", "nightwatch-webhook",
                Map.of(), Map.of(), Map.of(), null,
                List.of(
                        alert("firing", "fp-batch-1", "ServiceUnavailable", "demo-nginx"),
                        alert("firing", "fp-batch-2", "HighDiskUtilization", "linux-vm-01")
                )
        );
        var ack = webhookService.process(batch);
        assertEquals(2, ack.processedAlerts());
        assertEquals(2, ack.createdIncidents());

        String nginxIncId = store.findActiveIncidentIdByFingerprint("fp-batch-1").orElseThrow();
        IncidentRecord inc = store.findById(nginxIncId).orElseThrow();
        assertTrue(store.transitionIncidentLwt(inc, IncidentStatus.ANALYZING, null, null, null, null));

        webhookService.process(webhook("resolved", "fp-batch-1", "ServiceUnavailable", "demo-nginx"));
        assertEquals(IncidentStatus.AUTO_CLOSED, store.findById(nginxIncId).orElseThrow().status());
    }

    @Test
    void allowsExactlyOneWorkerToClaimQueueEntryUnderConcurrencyAndRecoversStaleLease() throws Exception {
        webhookService.process(webhook("firing", "fp-race-1", "HighCpuUtilization", "linux-vm-02"));
        String incId = store.findActiveIncidentIdByFingerprint("fp-race-1").orElseThrow();

        IncidentStore.QueueEntry target = null;
        for (int s = 0; s < properties.getProcessing().getShardCount(); s++) {
            for (var e : store.findQueueShardEntries("shard-" + s, 50)) {
                if (incId.equals(e.incidentId())) {
                    target = e;
                    break;
                }
            }
        }
        assertTrue(target != null);

        ExecutorService pool = Executors.newFixedThreadPool(6);
        List<Callable<Boolean>> tasks = new ArrayList<>();
        IncidentStore.QueueEntry finalTarget = target;
        Instant expiredLease = Instant.now().minusSeconds(10);
        for (int i = 0; i < 6; i++) {
            final int workerNum = i;
            tasks.add(() -> store.tryClaimQueueEntry(finalTarget, "worker-" + workerNum, expiredLease));
        }
        List<Future<Boolean>> results = pool.invokeAll(tasks);
        pool.shutdown();

        long winners = 0;
        for (Future<Boolean> f : results) {
            if (f.get()) winners++;
        }
        assertEquals(1, winners);

        IncidentRecord rec = store.findById(incId).orElseThrow();
        assertTrue(store.transitionIncidentLwt(rec, IncidentStatus.ANALYZING, null, null, null, null));

        var sweeper = new StaleLeaseRecoveryScheduler(store, auditService, properties);
        sweeper.recoverExpiredLeases();
        assertEquals(IncidentStatus.NEW, store.findById(incId).orElseThrow().status());
        assertTrue(auditService.getEventsForIncident(incId).stream()
                .anyMatch(e -> "STALE_LEASE_RECOVERED".equals(e.eventType())));
    }

    @Test
    void enforcesUserEmailUniquenessAutoAssignsResourceOwnerAndPersistsNotifications() {
        var eng = userService.createUser(
                new CreateUserRequest("sre@nightwatch.local", "Primary SRE", "strong-pass-123", Role.ENGINEER, "12345"),
                "bootstrap"
        );
        assertThrows(IllegalArgumentException.class, () -> userService.createUser(
                new CreateUserRequest("sre@nightwatch.local", "Dup", "strong-pass-123", Role.VIEWER, null),
                "bootstrap"
        ));

        resourceService.upsertResource(
                new UpsertResourceRequest("owned-host-01", "Owned Host", "HOST", "prod", "10.0.1.5", "HEALTHY", Map.of()),
                "bootstrap"
        );
        resourceService.assignOwner("owned-host-01", eng.userId(), "PRIMARY", "bootstrap");

        webhookService.process(webhook("firing", "fp-owned-1", "HighCpuUtilization", "owned-host-01"));
        String incId = store.findActiveIncidentIdByFingerprint("fp-owned-1").orElseThrow();
        IncidentRecord inc = store.findById(incId).orElseThrow();
        assertEquals(eng.userId(), inc.assignedEngineerId());

        notificationService.notifyIncident(inc, "RECOMMENDATION_READY", List.of("Check top"), "high_cpu v1.0.0");
        var detail = incidentService.getIncidentDetail(incId);
        assertEquals(1, detail.notifications().size());
        assertEquals("LOGGED_DEV_ONLY", detail.notifications().get(0).deliveryStatus());
        assertEquals("sre@nightwatch.local", detail.notifications().get(0).recipient());
    }

    private AlertmanagerWebhookRequest webhook(String status, String fp, String alertName, String resourceId) {
        return new AlertmanagerWebhookRequest(
                "4", "group", status, "nightwatch-webhook",
                Map.of(), Map.of(), Map.of(), null,
                List.of(alert(status, fp, alertName, resourceId))
        );
    }

    private AlertmanagerWebhookRequest.AlertItem alert(String status, String fp, String alertName, String resourceId) {
        return new AlertmanagerWebhookRequest.AlertItem(
                status,
                Map.of("alertname", alertName, "resource_id", resourceId, "severity", "critical"),
                Map.of("summary", alertName + " on " + resourceId),
                Instant.now().minusSeconds(30).toString(),
                "resolved".equals(status) ? Instant.now().toString() : "0001-01-01T00:00:00Z",
                null,
                fp
        );
    }
}
