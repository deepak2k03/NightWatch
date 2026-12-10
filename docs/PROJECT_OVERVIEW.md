# NightWatch — Project Overview

## Executive Summary

**NightWatch** is an enterprise-grade, AI-assisted infrastructure monitoring and incident management platform designed to detect real infrastructure failures, maintain durable incident lifecycles in Apache Cassandra 5.x, analyze incidents with a local-first Python AI agent grounded in versioned Markdown playbooks, and notify responsible engineers with actionable remediation guidance.

## Problem Statement

Modern operations teams face alert fatigue, fragmented telemetry, manual triage bottlenecks, and brittle runbooks. Small and mid-sized teams also face prohibitive SaaS observability/on-call costs and data-privacy concerns when sending infrastructure telemetry to external third-party LLM APIs.

## Solution Architecture

NightWatch solves these challenges using a local-first, open-source stack:

1. **Real Telemetry & Alerting:** Prometheus scrapes Node Exporter, cAdvisor, and Blackbox Exporter; Alertmanager groups and delivers authenticated webhooks to NightWatch.
2. **Durable Incident Core (Java 21 + Spring Boot + Cassandra 5.x):** Persists every incident, deduplicates repeated alert deliveries, executes an explicit incident state machine, claims work via atomic Cassandra LWT leases, and writes an immutable audit trail.
3. **Playbook-Grounded AI Analysis (Python 3.12 + FastAPI + LangGraph + Ollama):** Runs a bounded, deterministic-first analysis workflow that combines real metric context, resource history, and approved Markdown playbooks (`playbooks/`) to generate structured recommendations (`requires_human_intervention: true`).
4. **Actionable Notifications & Dashboard:** Dispatches notifications via pluggable providers (Telegram, SMTP Email, dev logger) and exposes an information-dense React + TypeScript console for triage, acknowledgment, and resolution.

## Core Design Guardrails

- **Zero mandatory paid cloud spend:** Runs completely locally via Docker Compose.
- **Graceful degradation:** If Ollama or `ai-service` is unavailable, engineers still receive raw incident details and deterministic playbook references.
- **Recommendation-first MVP:** Autonomous production infrastructure mutations are explicitly out of scope for the MVP.

See [REQUIREMENTS.md](REQUIREMENTS.md) and [ARCHITECTURE.md](ARCHITECTURE.md).
