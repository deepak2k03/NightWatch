# AGENTS.md — NightWatch Engineering Constitution

> **Purpose:** Central, always-active engineering instructions for all AI agents and contributors working in the **NightWatch** repository.

## 1. Platform Overview

**NightWatch** is an enterprise-grade, AI-powered infrastructure monitoring and incident management platform. It collects real infrastructure metrics via Prometheus & exporters, receives Alertmanager webhooks in a Java 21 Spring Boot modular monolith, persists incidents and audit history in Apache Cassandra 5.x, analyzes incidents via a Python 3.12 FastAPI + LangGraph + Ollama AI agent grounded in Markdown playbooks, notifies assigned engineers, verifies recovery, and presents an operational dashboard in React + TypeScript.

## 2. Antigravity Discovery & Workspace Conventions

This repository follows Antigravity's native customization discovery paths:

- **Root instructions:** `AGENTS.md` (this file — always active for the repository).
- **Modular rules:** `.agents/rules/*.md` (domain-specific engineering constraints).
- **Reusable skills & slash-command workflows:** `.agents/skills/<skill-name>/SKILL.md` (modern Antigravity skills replace deprecated `.agent/workflows/*.md` files so procedures work both semantically and via `/<skill-name>` slash commands).

## 3. Mandatory Pre-Task Protocol

Before implementing **any** task (including in a new conversation):

1. Read `AGENTS.md` and relevant files in `.agents/rules/`.
2. Load the matching skill(s) from `.agents/skills/<name>/SKILL.md`.
3. Inspect existing code, `docs/IMPLEMENTATION_STATUS.md`, `docs/ARCHITECTURE.md`, and `contracts/`.
4. Identify affected modules, schema/contract impacts, and dependencies.
5. Prepare a concise plan before editing code (do not advance past Phase gates with hidden failures).
6. Implement following module boundaries and quality standards.
7. Run relevant unit, contract, and integration tests.
8. Verify security, error handling, and architecture compliance.
9. Update affected `docs/`, `contracts/`, `CHANGELOG.md`, and `docs/IMPLEMENTATION_STATUS.md`.

## 4. Non-Negotiable Architecture Boundaries

| Component | Strict Ownership | Prohibited |
| :--- | :--- | :--- |
| **Java Backend (`backend/`)** | Incident lifecycle, state machine, Cassandra persistence, durable polling/leases, webhook ingestion, resource ownership, RBAC, notifications, audit trail, frontend REST APIs, AI invocation. | Spring AI, direct LLM calls, unbounded in-memory queues for durable work. |
| **Python AI Service (`ai-service/`)** | LangGraph workflow, LangChain tools/prompts, Ollama/LLM abstraction, playbook retrieval, context collection (via internal Java API + read-only Prometheus), structured output validation, guardrails. | Direct Cassandra writes, public exposure by default, arbitrary shell execution, autonomous infra mutations. |
| **React Frontend (`frontend/`)** | Incident management UI, dashboards, incident details/timeline, playbooks, resources, team/settings, TanStack Query state. | Business logic enforcement (backend enforces RBAC), duplicating full Grafana metric dashboards, hardcoded fake stats. |
| **Apache Cassandra 5.x (`database/`)** | Incidents, processing queue/leases, recommendations, audit events, resource owners, users, notification logs. | PostgreSQL/MySQL/MongoDB/Redis as app DBs; `ALLOW FILTERING` in normal queries; multi-table transactional assumptions; storing raw time-series metrics. |
| **Monitoring (`infrastructure/`)** | Prometheus, Alertmanager, Node Exporter, cAdvisor, Blackbox Exporter, Grafana, demo Nginx/MySQL. | Paid cloud monitoring/LLM APIs required for default local execution. |

## 5. Core Engineering Principles

- **Real functionality only:** No mocked services substituting for real monitoring, Cassandra, or Ollama in production/dev flows. Mocks belong exclusively in automated unit/component tests and isolated fixtures.
- **Local-first & zero mandatory cloud spend:** Must run locally on Docker Compose with lightweight dev profiles and zero paid SaaS dependencies.
- **Recommendation-first MVP:** AI generates playbook-grounded recommendations (`requires_human_intervention: true`). Autonomous remediation is out of scope for MVP.
- **Graceful degradation:** If Ollama or `ai-service` is down, Java persists the incident, records the failure, and still notifies the engineer with raw incident context + deterministic playbook reference.
- **Secrets & security:** Never commit `.env` secrets, credentials, or keys. Treat all alert labels/annotations and logs as untrusted input.
- **Truthful reporting:** Never claim builds, tests, or integrations pass unless actually executed and observed after the final edit.

## 6. Rule & Skill Index

### Rules (`.agents/rules/`)
- `project-rules.md` — MVP scope, non-negotiable stack, truthfulness, phase gates
- `architecture-rules.md` — Service boundaries, modular monolith, contract-first integration
- `frontend-rules.md` — React/TS/Tailwind/shadcn conventions and enterprise UI standards
- `backend-rules.md` — Java 21 Spring Boot package-by-feature, durability, timeouts, retries
- `ai-agent-rules.md` — Python 3.12 FastAPI, LangGraph, Ollama, guardrails, read-only tools
- `cassandra-rules.md` — Query-first modeling, LWTs, time buckets, migrations, CQL hygiene
- `infrastructure-rules.md` — Docker Compose profiles, Prometheus/Alertmanager, demo isolation
- `security-rules.md` — RBAC, service auth, input validation, prompt injection defense
- `testing-rules.md` — Test pyramids, Testcontainers, failure scenarios, deterministic mocks
- `documentation-rules.md` — Docs sync obligations, ADRs, `IMPLEMENTATION_STATUS.md`
- `git-rules.md` — Branching, commit hygiene, `.gitignore`, CI checks, no unapproved pushes

### Skills (`.agents/skills/`)
- **Domain skills:** `project-initialization`, `frontend-development`, `backend-development`, `ai-agent-development`, `cassandra-data-modeling`, `monitoring-configuration`, `playbook-authoring`, `api-development`, `testing`, `security-review`, `documentation`, `debugging`, `code-review`
- **Workflow skills (slash-command enabled):** `implement-feature`, `fix-bug`, `review-code`, `update-documentation`, `add-playbook`, `run-integration-tests`
