---
name: frontend-development
description: >-
  Use when building or modifying React, TypeScript, Tailwind CSS, shadcn/ui, TanStack Query,
  or Recharts features in the NightWatch frontend dashboard.
---

# Frontend Development

## When to Activate
- Creating or updating pages, components, hooks, API clients, or charts in `frontend/`.
- Integrating new backend endpoints or RBAC views in the NightWatch UI.

## Required Inputs
- Backend OpenAPI contract (`contracts/openapi/`) and `docs/API_REFERENCE.md`
- Design tokens and layout rules (`docs/FRONTEND_DESIGN_SYSTEM.md`)
- `.agents/rules/frontend-rules.md`

## Procedure
1. Inspect `contracts/openapi/` and `frontend/src/types/` to confirm exact request/response DTO shapes.
2. Add or update typed API functions in `frontend/src/services/` (never embed `fetch`/`axios` calls directly in UI components).
3. Wrap queries/mutations in TanStack Query hooks under `frontend/src/hooks/` with appropriate `queryKey`s, polling intervals (`VITE_POLL_INTERVAL_MS`), and cache invalidation.
4. Build presentation components under `frontend/src/features/<feature>/` or `frontend/src/components/` following `docs/FRONTEND_DESIGN_SYSTEM.md`:
   - High information density, restrained palette, semantic severity/status indicators.
   - Explicit loading, error (with retry), and empty states.
   - Accessible forms, keyboard navigation, and zero `any` types.
5. Guard routes by user role (`ADMIN`, `ENGINEER`, `VIEWER`) while relying on backend enforcement.
6. Write Vitest + React Testing Library tests covering rendering, loading/error states, and user interactions.

## Validation Steps
- Run `npm run lint`, `npx tsc --noEmit`, `npm test`, and `npm run build` inside `frontend/`.

## References
- `docs/FRONTEND_DESIGN_SYSTEM.md`
- `.agents/rules/frontend-rules.md`

## Expected Outputs
- Type-safe React feature modules connected to real backend APIs with passing lint, typecheck, unit tests, and production build.
