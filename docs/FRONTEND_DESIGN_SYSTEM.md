# NightWatch — Frontend Design System

> **Status:** Active (Phase 5)  
> **Scope:** Authoritative visual, layout, typography, color, state-handling, and accessibility standards for `frontend/`.

## 1. Design Philosophy

NightWatch is an enterprise infrastructure incident operations console (inspired by AWS Console, Google Cloud Console, and Grafana), not a marketing site or consumer dashboard. Every screen prioritizes:

- **High information density without visual clutter:** Compact 12px–14px controls, clean 1px hairlines, minimal corner radii (`6px`–`8px`), and structured tables over oversized decorative cards.
- **Restrained surface hierarchy:** Cool neutral slate surfaces (`#0B0F17` dark sidebar rail paired with crisp `#F8FAFC` / `#FFFFFF` operational canvas and `#E2E8F0` borders) so status and severity colors carry unmistakable meaning.
- **Zero AI-slop aesthetics:** No rainbow gradients, glassmorphism, floating hero cards, heavy drop shadows, decorative illustrations, or unrequested animations.
- **Data honesty:** Every KPI, chart series, badge, and table row maps strictly to live Java backend API responses or explicitly computed client aggregates of returned API records.

## 2. Typography & Numeric Discipline

- **Primary UI Font:** `Inter, -apple-system, BlinkMacSystemFont, "Segoe UI", sans-serif`
- **Monospace / Telemetry / ID Font:** `"JetBrains Mono", ui-monospace, SFMono-Regular, Menlo, Consolas, monospace`
- **Scale:**
  - Page title: `20px / 600` (`text-xl font-semibold tracking-tight`)
  - Section title: `14px / 600` (`text-sm font-semibold`)
  - Body / table cell: `13px–14px` (`text-sm` / `text-[13px]`)
  - Metadata / micro label / table header: `11px–12px` uppercase tracked (`text-[11px] font-medium uppercase tracking-wider text-slate-500`)
- **Tabular figures:** All counts, timestamps, latency values, and metric readings MUST apply `tabular-nums` (`font-variant-numeric: tabular-nums`) and monospace styling for IDs (`INC-*`, `USR-*`, correlation IDs).

## 3. Semantic Color Tokens

Semantic hues are reserved strictly for operational states, severity, and primary actions:

| Category | Token / Meaning | Visual Style |
| :--- | :--- | :--- |
| **Primary Action** | Interactive CTA / active link | Slate-900 / Indigo-600 (`#2563EB`) |
| **Severity: CRITICAL** | Immediate page-out failure | Red-700 text on Red-50 bg + Red-200 border |
| **Severity: HIGH / WARNING** | Degraded threshold breach | Amber-800 text on Amber-50 bg + Amber-200 border |
| **Severity: MEDIUM / INFO** | Informational / low urgency | Sky-700 text on Sky-50 bg + Sky-200 border |
| **Status: NEW / ANALYZING** | Active pipeline processing | Blue-700 text on Blue-50 bg + Blue-200 border |
| **Status: RECOMMENDATION_READY / AWAITING_ENGINEER** | Ready for engineer review | Indigo-700 text on Indigo-50 bg + Indigo-200 border |
| **Status: ACKNOWLEDGED** | Human owner actively triaging | Violet-700 text on Violet-50 bg + Violet-200 border |
| **Status: ESCALATED / FAILED** | Requires manual escalation | Rose-700 text on Rose-50 bg + Rose-200 border |
| **Status: RESOLVED / AUTO_CLOSED / UP / DELIVERED** | Verified healthy or completed | Emerald-700 text on Emerald-50 bg + Emerald-200 border |
| **Notification: LOGGED_DEV_ONLY** | Console-only dev acceptance | Slate-700 text on Slate-100 bg + Slate-300 border (distinct from `DELIVERED`) |

## 4. Layout Shell & Navigation

- **Left Navigation Rail (`224px` fixed on desktop, collapsible drawer on mobile):**
  - Top brand header (`NightWatch` + live polling status dot)
  - Primary operations group: `Overview`, `Incidents`, `Resources`, `Playbooks`
  - Administration group (`ADMIN` sees all; `ENGINEER` sees `Team` read-only): `Team`, `Audit Logs`, `Settings`
  - External telemetry link: `Grafana Dashboards` (opens configured Grafana URL without duplicating raw time-series dashboards inside React)
- **Top Utility Bar (`52px`):**
  - Current section breadcrumb / route title
  - Global polling interval indicator (`5s` live sync badge + manual refresh trigger where applicable)
  - Signed-in user identity pill (`fullName`, `ROLE` badge, sign-out action)

## 5. Required View States

Every API-backed page or panel MUST handle four explicit states cleanly:

1. **LoadingState:** Structured skeleton placeholders matching final table/card geometry (`animate-pulse bg-slate-200/70`), never bare spinners covering the whole screen without context.
2. **ErrorState:** Clear inline alert banner displaying HTTP status/message and a working `Retry` button wired to TanStack Query's `refetch()`.
3. **EmptyState:** Concise operational explanation and primary recovery action (e.g., reset active table filters or register a resource for admins).
4. **RBAC State:** Read-only users (`VIEWER`) never see mutating controls presented as broken; mutating controls are cleanly gated or hidden while backend RBAC remains authoritative.

## 6. Accessibility & Keyboard Standards

- All interactive elements use native `<button>`, `<a>`, `<input>`, `<select>`, and `<textarea>` semantics with visible focus rings (`focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600`).
- Contrast meets WCAG AA (`>= 4.5:1` for body text).
- Modal dialogs support `Escape` dismissal, descriptive `aria-labelledby`, and form validation errors announced in-place.
