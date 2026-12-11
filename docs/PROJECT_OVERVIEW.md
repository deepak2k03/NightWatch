# NightWatch — Project Overview & How It Works

## Executive Summary

**NightWatch** is an enterprise-grade, AI-assisted infrastructure monitoring and incident management platform designed to detect real infrastructure failures, maintain durable incident lifecycles in Apache Cassandra 5.x, analyze incidents with a local-first Python AI agent grounded in versioned Markdown playbooks, and notify responsible engineers with actionable remediation guidance.

## Problem Statement

Modern operations teams face alert fatigue, fragmented telemetry, manual triage bottlenecks, and brittle runbooks. Small and mid-sized teams also face prohibitive SaaS observability/on-call costs and data-privacy concerns when sending infrastructure telemetry to external third-party LLM APIs.

## How NightWatch Works End-to-End

1. **Telemetry Collection (`infrastructure/`):**
   - `Node Exporter` (`:9100`) exports Linux host CPU, memory, and filesystem metrics.
   - `cAdvisor` (`:8080` internal) exports container CPU/memory usage.
   - `Blackbox Exporter` (`:9115`) actively probes HTTP (`demo-nginx /healthz`) and TCP (`demo-mysql :3306`) availability.
   - `Prometheus` (`:9090`) scrapes all exporters every `15s`, evaluates alert rules (`HighCpuUtilization`, `ServiceUnavailable`, `HighDiskUtilization`), and exposes read-only PromQL query APIs + `Grafana` (`:3000`) dashboards.
2. **Webhook Ingestion & Deduplication (`backend/` + `database/`):**
   - When an alert threshold breaches for its configured window (e.g., `1m` for `ServiceUnavailable`), `Alertmanager` (`:9093`) batches and posts a webhook to `POST /api/v1/webhooks/alertmanager` with `X-Webhook-Token` / Bearer auth.
   - The Java 21 Spring Boot backend normalizes each alert, assigns the resource's `PRIMARY` engineer if configured, and executes a **Cassandra Lightweight Transaction (`IF NOT EXISTS`)** on `active_incidents_by_fingerprint`. Duplicate firing deliveries update `last_seen_at` and log `DUPLICATE_ALERT_SUPPRESSED` instead of opening duplicate incidents. New incidents are persisted in `NEW` state across denormalized tables and enqueued in `incident_queue_by_bucket`, returning `202 Accepted` immediately without blocking on AI.
3. **Durable Background Triage & State Machine (`backend/`):**
   - `IncidentProcessingScheduler` polls shard buckets and acquires a Cassandra LWT lease (`NEW -> ANALYZING`, protecting against duplicate worker execution and surviving backend restarts via `StaleLeaseRecoveryScheduler`).
4. **Playbook-Grounded AI Analysis (`ai-service/` + `playbooks/` + `Ollama`):**
   - Java calls `POST /internal/v1/analyze` on the private Python FastAPI service (`X-Internal-Token` + `X-Correlation-ID`).
   - A LangGraph `StateGraph` (`IncidentAnalysisGraph`) retrieves read-only incident/resource/history context from Java (`/internal/v1/**`), performs deterministic playbook lookup from `playbooks/registry.json`, queries Prometheus metrics, wraps untrusted alert text inside boundary delimiters, and invokes local Ollama (`qwen3:4b`) for structured Pydantic-validated JSON recommendations (`requires_human_intervention: true`).
   - If the AI service or Ollama fails/times out across retries, Java safely degrades (`ESCALATED`) and attaches the deterministic playbook reference (`service_down`, `high_cpu`, `disk_full`).
5. **Engineer Notification & Investigation UI (`backend/` + `frontend/`):**
   - `NotificationService` resolves the recipient (`TelegramNotificationProvider`, `EmailNotificationProvider`, or dev-only `LoggingNotificationProvider`), deduplicates via `dedupKey`, retries up to 2 attempts, persists exact outcomes (`DELIVERED`, `LOGGED_DEV_ONLY`, `FAILED`) in `notifications_by_incident`, and advances the incident to `AWAITING_ENGINEER`.
   - Engineers sign in to the React + TypeScript dashboard (`http://127.0.0.1:5173`), inspect metric evidence, AI steps + risk levels, playbook runbook, notification delivery status, and chronological audit events, then `Acknowledge` (`AWAITING_ENGINEER`/`ESCALATED` → `ACKNOWLEDGED`) and `Resolve` (`RESOLVED`).
6. **Recovery Detection:**
   - When the failed target recovers, Prometheus + Alertmanager send a `status=resolved` webhook. Java conditionally transitions active incidents (`NEW` / `ANALYZING` / `RECOMMENDATION_READY` / `AWAITING_ENGINEER` / `ESCALATED`) to `AUTO_CLOSED` and clears `active_incidents_by_fingerprint` so future recurrences open fresh incidents cleanly.

## Core Design Guardrails

- **Zero mandatory paid cloud spend:** Runs completely locally via Docker Compose.
- **Graceful degradation:** If Ollama or `ai-service` is unavailable, engineers still receive raw incident context and deterministic playbook references.
- **Recommendation-first MVP:** Autonomous production infrastructure mutations are explicitly out of scope for the MVP.

## Deep-Dive Documentation Map

- [System Architecture](ARCHITECTURE.md) & [Diagrams](diagrams/system-architecture.md)
- [Technology Stack & Rationale](TECH_STACK.md) & [ADRs](adr/README.md)
- [Incident Lifecycle](INCIDENT_LIFECYCLE.md), [Service Communication](SERVICE_COMMUNICATION.md), & [API Reference](API_REFERENCE.md)
- [Cassandra Design](DATABASE_DESIGN.md) & [Query Patterns](CASSANDRA_QUERY_PATTERNS.md)
- [AI Agent Design](AI_AGENT_DESIGN.md), [LangGraph Workflow](LANGGRAPH_WORKFLOW.md), [AI Tools](AI_TOOLS.md), & [Prompts](PROMPT_MANAGEMENT.md)
- [Monitoring Guide](MONITORING_GUIDE.md) & [Notifications Guide](NOTIFICATIONS_GUIDE.md)
