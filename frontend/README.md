# NightWatch Frontend (`frontend/`)

> **Status:** Planned (Phase 5) — Directory scaffolded in Phase 0.

## Purpose & Responsibilities
Enterprise incident management and AI-assisted remediation dashboard built with React, strict TypeScript, Vite, Tailwind CSS, shadcn/ui, TanStack Query, React Router, Lucide Icons, and Recharts.

## Key Features (Planned)
- Overview dashboard with live incident KPIs, trends, and resource health summaries.
- Incident search, filtering, sorting, pagination, and detailed incident investigation view (evidence, AI recommendations, playbook reference, timeline, acknowledge/resolve controls).
- Resource inventory, playbook viewer, team/RBAC management, audit logs, and notification settings.

## Dependencies & Prerequisites
- Node.js 22+ and npm 10+
- Running Java Backend (`VITE_API_BASE_URL`, default `http://localhost:8080/api/v1`)

## Setup (Once Phase 5 Is Initialized)
```bash
cd frontend
npm ci
npm run dev
```

See [docs/ARCHITECTURE.md](../docs/ARCHITECTURE.md) and [`.agents/rules/frontend-rules.md`](../.agents/rules/frontend-rules.md). (`docs/FRONTEND_DESIGN_SYSTEM.md` will be added in Phase 5.)
