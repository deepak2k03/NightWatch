# NightWatch Frontend (`frontend/`)

> **Status:** Implemented (Phase 5) — Verified with ESLint, strict `tsc --noEmit`, Vitest, Vite production build, and unprivileged Nginx container (`127.0.0.1:5173`).

## Purpose & Responsibilities
Enterprise infrastructure incident operations dashboard built with React 18, strict TypeScript (`strict: true`), Vite, Tailwind CSS, shadcn-style UI primitives, TanStack Query (`5s` configurable polling), React Router, Lucide Icons, and Recharts.

## Implemented Views
- `/login` — JWT authentication screen backed by `/api/v1/auth/login` and `/api/v1/auth/me`
- `/` — Overview dashboard with live KPIs, status/severity Recharts distributions, recent incidents, and monitored resource health
- `/incidents` — Search, status/severity/resource filters, column sorting, and server-side pagination
- `/incidents/:incidentId` — Investigation view: metric evidence, AI analysis & parsed step risk levels, retrieved Markdown playbook viewer, notification delivery statuses (`DELIVERED` vs `LOGGED_DEV_ONLY`), chronological audit timeline, and `Acknowledge` / `Resolve` workflows
- `/resources` — Monitored infrastructure inventory & primary/secondary owner assignment (`ADMIN`)
- `/playbooks` — Master-detail remediation playbook catalog (`high_cpu`, `disk_full`, `service_down`)
- `/team` — Team directory, active/disabled status toggles, and user creation (`ADMIN`)
- `/audit-logs` — Daily UTC partition audit viewer (`ADMIN`)
- `/settings` — Active notification provider toggles and Grafana link (`ADMIN`)

## Folder Structure (`src/`)
- `app/` — Router and TanStack Query provider (`App.tsx`)
- `features/` — Domain screens (`auth/`, `dashboard/`, `incidents/`, `resources/`, `playbooks/`, `team/`, `audit/`, `settings/`)
- `components/` — Reusable `ui/`, `layout/`, `charts/`, and `shared/` (`Badges`, `StateViews`, `ProtectedRoute`, `MarkdownBlock`)
- `services/` — Typed `fetch` API modules (`apiClient.ts`, `authApi.ts`, `incidentsApi.ts`, `resourcesApi.ts`, `playbooksApi.ts`, `usersApi.ts`, `auditApi.ts`, `settingsApi.ts`)
- `hooks/` — `AuthContext` and TanStack Query hooks
- `types/` — Strict TypeScript DTOs aligned with `backend/` and `contracts/openapi/`
- `utils/` — Date formatting, JSON step parsing, Tailwind `cn()`, env helpers

## Local Development & Verification
```bash
cd frontend
npm ci
npm run lint
npx tsc --noEmit
npm test
npm run build
npm run dev
```

See [docs/FRONTEND_DESIGN_SYSTEM.md](../docs/FRONTEND_DESIGN_SYSTEM.md) and [`.agents/rules/frontend-rules.md`](../.agents/rules/frontend-rules.md).
