package com.nightwatch.notification;

import com.nightwatch.audit.AuditService;
import com.nightwatch.common.Role;
import com.nightwatch.common.Severity;
import com.nightwatch.config.NightWatchProperties;
import com.nightwatch.incident.IncidentStatus;
import com.nightwatch.incident.dto.IncidentRecord;
import com.nightwatch.user.UserService;
import com.nightwatch.user.UserStore;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.Instant;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class NotificationServiceTest {

    @Mock
    private NotificationStore notificationStore;
    @Mock
    private UserService userService;
    @Mock
    private AuditService auditService;

    @Test
    void devLoggerRecordsLoggedDevOnlyRatherThanDeliveredAndSuppressesDuplicates() {
        var props = new NightWatchProperties();
        props.getNotifications().setProviders(List.of("log"));
        var service = new NotificationService(
                List.of(new LoggingNotificationProvider()),
                notificationStore, userService, auditService, props
        );

        var inc = sampleIncident("USR-1");
        when(userService.findEntityById("USR-1")).thenReturn(Optional.of(
                new UserStore.UserEntity("USR-1", "eng@nightwatch.local", "Eng", "hash", Role.ENGINEER, null, true, Instant.now(), Instant.now())
        ));
        when(notificationStore.findByIncident("INC-500")).thenReturn(List.of());

        service.notifyIncident(inc, "RECOMMENDATION_READY", List.of("Check logs"), "service_down v1.0.0");

        ArgumentCaptor<NotificationStore.NotificationLogDto> captor = ArgumentCaptor.forClass(NotificationStore.NotificationLogDto.class);
        verify(notificationStore).saveLog(captor.capture());
        assertEquals("LOGGED_DEV_ONLY", captor.getValue().deliveryStatus());
        assertEquals("eng@nightwatch.local", captor.getValue().recipient());

        // Second call with existing LOGGED_DEV_ONLY entry must suppress duplicate notification
        when(notificationStore.findByIncident("INC-500")).thenReturn(List.of(captor.getValue()));
        service.notifyIncident(inc, "RECOMMENDATION_READY", List.of("Check logs"), "service_down v1.0.0");
        verify(notificationStore, times(1)).saveLog(any());
    }

    @Test
    void recordsFailedAfterRetriesWhenExternalProviderRejectsDelivery() {
        NotificationProvider failingTelegram = mock(NotificationProvider.class);
        when(failingTelegram.channelName()).thenReturn("telegram");
        when(failingTelegram.send(any())).thenReturn(
                new NotificationProvider.DeliveryResult(false, true, "FAILED", null, "HTTP 502 Bad Gateway")
        );

        var props = new NightWatchProperties();
        props.getNotifications().setProviders(List.of("telegram"));
        props.getNotifications().setTelegramDefaultChatId("99999");
        var service = new NotificationService(
                List.of(failingTelegram), notificationStore, userService, auditService, props
        );

        when(notificationStore.findByIncident("INC-500")).thenReturn(List.of());
        service.notifyIncident(sampleIncident(null), "ESCALATED", List.of("Manual triage"), "service_down");

        verify(failingTelegram, times(2)).send(any());
        verify(notificationStore).saveLog(argThat(dto ->
                "FAILED".equals(dto.deliveryStatus())
                        && dto.attemptCount() == 2
                        && "HTTP 502 Bad Gateway".equals(dto.errorMessage())
        ));
        verify(auditService).recordEvent(eq("INC-500"), eq("NOTIFICATION_FAILED"), any(), any(), any(), any());
    }

    @Test
    void rejectsUnsupportedChannelUpdates() {
        var props = new NightWatchProperties();
        var service = new NotificationService(
                List.of(new LoggingNotificationProvider()), notificationStore, userService, auditService, props
        );
        assertThrows(IllegalArgumentException.class,
                () -> service.updateActiveChannels(List.of("unknown-channel"), "admin"));
        verify(auditService, never()).recordEvent(any(), any(), any(), any(), any(), any());
    }

    private IncidentRecord sampleIncident(String engineerId) {
        Instant now = Instant.now();
        return new IncidentRecord(
                "INC-500", "fp-500", "SERVICE_DOWN", "demo-nginx", Severity.CRITICAL,
                IncidentStatus.RECOMMENDATION_READY, "Service down", "Probe failed",
                0.0, 1.0, "up", "service_down", engineerId, Map.of(), Map.of(),
                "corr-500", now, now, null, null, null, null, now, 2L
        );
    }
}
