# NightWatch API Contracts (`contracts/`)

> **Status:** Initial MVP contracts defined in Phase 0.

## Purpose & Responsibilities
Single source of truth for NightWatch HTTP APIs, webhook payloads, and Java ↔ Python internal service contracts.

## Contents
- `openapi/nightwatch-public-api.yaml` — Public REST API (`/api/v1/**`, auth, incidents, resources, playbooks, users, audit, settings, Alertmanager webhook).
- `openapi/nightwatch-internal-api.yaml` — Internal Java ↔ Python REST API (`/internal/v1/**`).
- `schemas/` — JSON Schemas for `analyze-request`, `analyze-response`, and `alertmanager-webhook`.
- `examples/` — Validated example JSON payloads for contract tests and documentation.

See [docs/API_REFERENCE.md](../docs/API_REFERENCE.md) and [docs/SERVICE_COMMUNICATION.md](../docs/SERVICE_COMMUNICATION.md).
