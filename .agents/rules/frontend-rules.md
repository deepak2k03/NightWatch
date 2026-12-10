# Frontend Rules — NightWatch

## Folder Structure & Separation
- Organize `frontend/src/` under `app/`, `features/{dashboard,incidents,resources,playbooks,team,audit,settings,auth}/`, `components/{ui,layout,charts,shared}/`, `services/`, `hooks/`, `types/`, `utils/`, `styles/`, and `assets/`.
- Keep API calls (`services/`) and TanStack Query hooks (`hooks/`) strictly separate from presentational components.

## TypeScript & State Standards
- Enable strict TypeScript (`strict: true`); forbid `any` unless justified at an untyped boundary and immediately narrowed.
- Use TanStack Query for all server state and polling (default 5s configurable via `VITE_POLL_INTERVAL_MS`); do not add SSE/WebSockets without an ADR.
- Define DTO interfaces aligned with `contracts/openapi/`.

## Enterprise UI & UX Constraints
- Follow the design system in `docs/FRONTEND_DESIGN_SYSTEM.md` (high information density, restrained neutral/semantic palette, crisp typography, clear status & severity badges, responsive tables).
- Avoid AI-slop aesthetics: no excessive gradients, glassmorphism, oversized rounded cards, heavy drop shadows, decorative illustrations, or landing-page fluff.
- Every view must implement explicit loading skeletons, error states with retry, and meaningful empty states.
- Use semantic HTML, keyboard navigation, and accessible contrast (`WCAG AA`).
- Enforce protected routes for UX, knowing backend RBAC is authoritative.
- Never hardcode fake dashboard numbers or ship dead/placeholder buttons.
