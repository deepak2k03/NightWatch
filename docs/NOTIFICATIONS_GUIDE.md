# NightWatch — Notifications Setup & Testing Guide

> **Implementation:** [`NotificationService.java`](../backend/src/main/java/com/nightwatch/notification/NotificationService.java), [`NotificationStore.java`](../backend/src/main/java/com/nightwatch/notification/NotificationStore.java), [`TelegramNotificationProvider.java`](../backend/src/main/java/com/nightwatch/notification/TelegramNotificationProvider.java), [`EmailNotificationProvider.java`](../backend/src/main/java/com/nightwatch/notification/EmailNotificationProvider.java)  
> **Architecture & Sequence Diagrams:** [Notification Architecture Diagrams](diagrams/notification-architecture.md)

## 1. How the Notification Subsystem Works

1. **Triggers (`IncidentProcessingScheduler`):** Dispatches occur only after background AI processing reaches `RECOMMENDATION_READY`, `ESCALATED`, or `AI_EXHAUSTED_FALLBACK`.
2. **Recipient Resolution (`NotificationService` + `UserService`):**
   - Reads the incident's `assignedEngineerId` (auto-populated from `resource_owners` `PRIMARY` owner at alert ingestion).
   - `smtp` requires the assignee's `email` (`unassigned-no-email` -> `FAILED` if absent).
   - `telegram` uses the assignee's `telegramChatId` if present, otherwise falls back to `TELEGRAM_DEFAULT_CHAT_ID`.
   - `log` logs to backend stdout and tags recipient `email` or `dev-console`.
3. **Deduplication & Bounded Retries:**
   - Queries Cassandra `notifications_by_incident` and skips any `<incidentId>:<triggerType>:<channel>:<recipient>` `dedupKey` already marked `DELIVERED` or `LOGGED_DEV_ONLY`.
   - Each enabled provider in `activeChannels` (`NOTIFICATION_PROVIDERS`, adjustable at runtime via `PUT /api/v1/settings/notifications`) executes up to **2 attempts**.
4. **Honest Delivery Tracking & Audit:**
   - External acceptance (`Telegram` `"ok": true` or `SMTP` `JavaMailSender.send` success) records **`DELIVERED`**; dev console logging explicitly records **`LOGGED_DEV_ONLY`**; rejected/failing sends record **`FAILED`** alongside `errorMessage`, and every outcome writes a `NOTIFICATION_<STATUS>` event to `incident_events_by_id` and `audit_logs_by_day`.

See [diagrams/notification-architecture.md](diagrams/notification-architecture.md) for full Mermaid flowchart and sequence diagrams.

## 2. When Notifications Are Sent vs. Suppressed

NightWatch dispatches notifications only **after** background AI triage finishes or exhausts retries:

- **Sent:**
  1. `RECOMMENDATION_READY`: AI analysis succeeds (`ANALYSIS_COMPLETED` / `INSUFFICIENT_DATA`) and incident transitions toward `AWAITING_ENGINEER`.
  2. `ESCALATED`: `ai-service` returns `ANALYSIS_ESCALATED` (e.g., Ollama down, invalid output after repair retries, missing playbook).
  3. `AI_EXHAUSTED_FALLBACK`: Java cannot reach `ai-service` / hits timeouts across `max-retries` (`3`) and escalates with raw incident context + predefined playbook ID.
- **Intentionally Suppressed:**
  - Duplicate firing Alertmanager webhooks (`DUPLICATE_ALERT_SUPPRESSED`).
  - Transient outages that resolve (`AUTO_CLOSED`) before AI triage finishes.
  - Intermediate retry attempts (`AI_RETRY_SCHEDULED`).
  - Duplicate deliveries for the same `<incidentId>:<triggerType>:<channel>:<recipient>` `dedupKey`.
  - Manual acknowledge, resolve, and `AUTO_CLOSED` updates.

> **Note:** Default `.env` starts with `NOTIFICATION_PROVIDERS=log`, which logs alerts (`LOGGED_DEV_ONLY`) to the backend console and Incident Details UI without sending Telegram messages or emails.

---

## 3. Setting Up Telegram Notifications

1. **Create Bot (`TELEGRAM_BOT_TOKEN`):**
   - Message `@BotFather` in Telegram, run `/newbot`, and copy the HTTP API token.
2. **Start Chat & Fetch Your `chat_id` (`TELEGRAM_DEFAULT_CHAT_ID`):**
   - Open `t.me/<your_bot_username>`, tap **Start**, and send any message (e.g. `hi`). *(Required — Telegram rejects bots messaging users who have not initiated a chat.)*
   - Open `https://api.telegram.org/bot<YOUR_BOT_TOKEN>/getUpdates` in your browser and copy `"chat": { "id": <NUMBER> }`.
3. **Update `.env`:**
   ```dotenv
   NOTIFICATION_PROVIDERS=telegram,log
   TELEGRAM_BOT_TOKEN=<your_bot_token>
   TELEGRAM_DEFAULT_CHAT_ID=<your_chat_id>
   ```
4. **Routing Priority:** If the affected resource has an assigned primary engineer with a non-empty `telegramChatId`, NightWatch sends to the engineer's Chat ID; otherwise it falls back to `TELEGRAM_DEFAULT_CHAT_ID`. *(Never assign dummy test Chat IDs such as `10001` to demo resources when testing real Telegram delivery.)*

---

## 4. Setting Up Email (SMTP) Notifications

Because `application.yml` configures `mail.smtp.auth: true`, use an authenticated SMTP account (e.g., Gmail App Password, Outlook, or Mailtrap):

1. **For Gmail:** Enable 2-Step Verification on your Google Account → create an **App Password** under Security → copy the 16-character password (no spaces).
2. **Update `.env`:**
   ```dotenv
   NOTIFICATION_PROVIDERS=smtp,telegram,log
   SMTP_HOST=smtp.gmail.com
   SMTP_PORT=587
   SMTP_USERNAME=your.email@gmail.com
   SMTP_PASSWORD=your16charapppassword
   SMTP_FROM_ADDRESS=your.email@gmail.com
   SMTP_STARTTLS=true
   ```
3. **Assign a Resource Owner with a Real Email *(Mandatory for SMTP)*:**
   Unlike Telegram, `EmailNotificationProvider` has **no** default email fallback and requires `recipientEmail` from the resource's assigned engineer (`"No recipient email address available"` if unassigned):
   - In the NightWatch UI (`http://127.0.0.1:5173/team`), click **Add User** with your real email address and role `ENGINEER` (leave `Telegram Chat ID` blank to use `TELEGRAM_DEFAULT_CHAT_ID`, or enter your Chat ID).
   - Under **Resources** (`http://127.0.0.1:5173/resources`), click **Assign** on `demo-nginx` (and `linux-vm-01` / `demo-mysql`), select that user, and assign tier **`PRIMARY`**.

---

## 5. Applying `.env` Changes

1. **Recreate `java-backend`** *(remember `docker compose restart` does **not** reload edited `.env` values — `up -d` is required)*:
   ```powershell
   docker compose --profile core up -d java-backend
   ```
2. Open `http://127.0.0.1:5173/settings` and confirm each enabled channel (`TELEGRAM`, `SMTP`, `LOG`) shows **`CONFIGURED`** and checked.

---

## 6. How to Test Whether Notifications Are Arriving

### Option A — Real End-to-End Monitoring Outage Test (Recommended)
Exercises the full pipeline (Blackbox Exporter → Prometheus → Alertmanager → Java → Ollama → Telegram/Email):

1. Stop the designated demo container:
   ```powershell
   .\tests\chaos\run_demo_fault.ps1 -Scenario service-down -ConfirmDemoFault
   ```
2. Watch `http://127.0.0.1:5173/incidents`:
   - Within ~`75–90s`, Prometheus fires `ServiceUnavailable` (`demo-nginx`).
   - Once Ollama completes analysis (~`30–100s` on CPU), the status changes from `ANALYZING` to `AWAITING_ENGINEER` (or `ESCALATED` on timeout) and dispatches notifications.
3. Check your **Telegram bot chat** and **Email inbox**, and verify **`DELIVERED`** inside the incident's **Notification Delivery Status** card (`http://127.0.0.1:5173/incidents/<incidentId>`).
4. Restore `demo-nginx` when finished:
   ```powershell
   .\tests\chaos\run_demo_fault.ps1 -Scenario recover
   ```
   *(Wait ~`90s` until the incident becomes **`AUTO_CLOSED`** before running another `service-down` test; otherwise Alertmanager suppresses repeat firing alerts for the already-open fingerprint.)*

### Option B — Fast Direct Webhook Test (Skips Prometheus `1m` Wait)
To test notification delivery quickly via PowerShell without stopping containers (reads `NIGHTWATCH_WEBHOOK_SECRET` from `.env` in-memory):

```powershell
$sec = (Get-Content .\.env | Where-Object { $_ -match '^NIGHTWATCH_WEBHOOK_SECRET=' }) -replace '^NIGHTWATCH_WEBHOOK_SECRET=', ''
$fp = "notif-test-" + ([guid]::NewGuid().ToString("N").Substring(0,6))
$now = (Get-Date).ToUniversalTime().ToString("yyyy-MM-ddTHH:mm:ssZ")
$body = @{
  version = "4"; status = "firing"; receiver = "nightwatch-webhook"
  alerts = @(@{
    status = "firing"; fingerprint = $fp; startsAt = $now
    labels = @{ alertname = "ServiceUnavailable"; severity = "critical"; incident_type = "SERVICE_DOWN"; playbook_id = "service_down"; resource_id = "demo-nginx" }
    annotations = @{ summary = "Manual notification test on demo-nginx"; observed_value = "0"; threshold = "1"; unit = "up" }
  })
} | ConvertTo-Json -Depth 5
Invoke-RestMethod -Method Post -Uri "http://127.0.0.1:8080/api/v1/webhooks/alertmanager" -Headers @{ "X-Webhook-Token" = $sec } -ContentType "application/json" -Body $body
```

Once your Telegram/Email notification arrives, close the test incident by sending the matching `resolved` webhook (same `$fp` and `"status": "resolved"`) or clicking **Acknowledge → Mark Resolved** in the NightWatch UI.

---

## 7. Inspecting Delivery Status & Troubleshooting Failures

Check **Incident Details → Notification Delivery Status** (and timeline) or backend logs (`docker logs --tail 50 nightwatch-java-backend`):

| Recorded Status | Meaning | Action if Unexpected |
| :--- | :--- | :--- |
| **`DELIVERED`** | Telegram API (`ok: true`) or SMTP server accepted the message | Check spam folder for SMTP; verify Telegram notifications aren't muted |
| **`LOGGED (DEV ONLY)`** | Logged to backend stdout only (`log` channel) | Confirm `smtp`/`telegram` are listed in `NOTIFICATION_PROVIDERS` and container recreated with `up -d` |
| **`FAILED`** | Delivery rejected after 2 attempts; exact reason stored in `errorMessage` | See common causes below |

Common `FAILED` errors:
- **`Bad Request: chat not found`** — Either you have not tapped **Start** (`/start`) in Telegram on the bot, or the resource is assigned to an engineer with an invalid `telegramChatId` (such as test ID `10001`).
- **`No recipient email address available`** — The affected resource (`demo-nginx`, `linux-vm-01`, etc.) has no assigned owner under **Resources** (`http://127.0.0.1:5173/resources`), or the assigned user lacks an email address.
- **SMTP Authentication failure** — Use a 16-character **App Password** for Gmail (`mail.smtp.auth: true` is active in `application.yml`).
