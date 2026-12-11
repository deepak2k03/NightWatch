# Notification Architecture & Delivery Diagrams

> **Source Code:** [`NotificationService.java`](../../backend/src/main/java/com/nightwatch/notification/NotificationService.java), [`NotificationStore.java`](../../backend/src/main/java/com/nightwatch/notification/NotificationStore.java), [`TelegramNotificationProvider.java`](../../backend/src/main/java/com/nightwatch/notification/TelegramNotificationProvider.java), [`EmailNotificationProvider.java`](../../backend/src/main/java/com/nightwatch/notification/EmailNotificationProvider.java), [`LoggingNotificationProvider.java`](../../backend/src/main/java/com/nightwatch/notification/LoggingNotificationProvider.java)

## 1. End-to-End Routing, Deduplication & Retry Flow

```mermaid
flowchart TD
    T1["IncidentProcessingScheduler: RECOMMENDATION_READY"] --> NS["NotificationService.notifyIncident()"]
    T2["IncidentProcessingScheduler: ESCALATED"] --> NS
    T3["IncidentProcessingScheduler: AI_EXHAUSTED_FALLBACK"] --> NS

    NS --> US["UserService.findEntityById(assignedEngineerId)"]
    US --> MSG["Build NotificationMessage via NotificationFormatter (incidentId, severity, resourceId, metrics, playbook, URL)"]
    MSG --> LOGS["NotificationStore.findByIncident(incidentId)"]
    LOGS --> LOOP["Loop over activeChannels (NOTIFICATION_PROVIDERS)"]

    LOOP --> RECIP["Resolve recipientLabel per channel"]
    RECIP -->|"smtp"| RE["Use assignee.email or 'unassigned-no-email'"]
    RECIP -->|"telegram"| RT["Use assignee.telegramChatId -> fallback TELEGRAM_DEFAULT_CHAT_ID"]
    RECIP -->|"log"| RL["Use assignee.email or 'dev-console'"]

    RE --> DEDUP{"dedupKey already DELIVERED or LOGGED_DEV_ONLY?"}
    RT --> DEDUP
    RL --> DEDUP

    DEDUP -->|"Yes"| SKIP["Skip duplicate send"]
    DEDUP -->|"No"| RETRY["Attempt send via NotificationProvider (up to 2 attempts)"]

    RETRY -->|"Accepted (external=true)"| ST_DEL["DELIVERED (with providerMessageId)"]
    RETRY -->|"Accepted (external=false)"| ST_DEV["LOGGED_DEV_ONLY (console only)"]
    RETRY -->|"Rejected / Exception after 2 tries"| ST_FAIL["FAILED (with errorMessage)"]

    ST_DEL --> SAVE["Persist to Cassandra notifications_by_incident"]
    ST_DEV --> SAVE
    ST_FAIL --> SAVE
    SAVE --> AUD["AuditService.recordEvent('NOTIFICATION_<STATUS>')"]
```

## 2. Internal Component Sequence Diagram

```mermaid
sequenceDiagram
    autonumber
    participant Sched as IncidentProcessingScheduler
    participant NS as NotificationService
    participant User as UserService (Cassandra)
    participant Store as NotificationStore (Cassandra)
    participant TG as TelegramNotificationProvider
    participant SMTP as EmailNotificationProvider
    participant LogP as LoggingNotificationProvider
    participant Audit as AuditService

    Sched->>NS: notifyIncident(incident, triggerType, recommendations, playbookRef)
    opt incident.assignedEngineerId != null
        NS->>User: findEntityById(assignedEngineerId)
        User-->>NS: email & telegramChatId
    end
    NS->>Store: findByIncident(incidentId)
    Store-->>NS: existing NotificationLogDto list

    loop For each channel in activeChannels
        Note over NS: Compute dedupKey = incidentId:triggerType:channel:recipientLabel
        alt Already DELIVERED or LOGGED_DEV_ONLY
            NS-->>NS: Skip duplicate dispatch
        else Eligible to dispatch
            loop Attempt 1..2 while not accepted
                alt channel == "telegram"
                    NS->>TG: send(NotificationMessage)
                    TG-->>TG: Format text via NotificationFormatter
                    TG->>TG: POST api.telegram.org/bot<TOKEN>/sendMessage
                    TG-->>NS: DeliveryResult(accepted, external=true, DELIVERED/FAILED)
                else channel == "smtp"
                    NS->>SMTP: send(NotificationMessage)
                    SMTP-->>SMTP: Require non-empty recipientEmail & JavaMailSender
                    SMTP->>SMTP: JavaMailSender.send(SimpleMailMessage)
                    SMTP-->>NS: DeliveryResult(accepted, external=true, DELIVERED/FAILED)
                else channel == "log"
                    NS->>LogP: send(NotificationMessage)
                    LogP-->>NS: DeliveryResult(accepted=true, external=false, LOGGED_DEV_ONLY)
                end
            end
            NS->>Store: INSERT INTO notifications_by_incident
            NS->>Audit: recordEvent(incidentId, NOTIFICATION_<STATUS>, ...)
        end
    end
```
