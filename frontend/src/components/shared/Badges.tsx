import type { IncidentStatus, Role, Severity } from '@/types/api';
import { cn } from '@/utils/cn';

const badgeBase =
  'inline-flex items-center rounded border px-1.5 py-0.5 text-[11px] font-medium leading-tight tracking-tight';

const SEVERITY_STYLES: Record<Severity, string> = {
  CRITICAL: 'border-red-200 bg-red-50 text-red-700',
  HIGH: 'border-amber-200 bg-amber-50 text-amber-800',
  MEDIUM: 'border-sky-200 bg-sky-50 text-sky-700',
  LOW: 'border-slate-200 bg-slate-100 text-slate-700',
};

const STATUS_STYLES: Record<IncidentStatus, string> = {
  NEW: 'border-blue-200 bg-blue-50 text-blue-700',
  ANALYZING: 'border-blue-200 bg-blue-50 text-blue-700',
  RECOMMENDATION_READY: 'border-indigo-200 bg-indigo-50 text-indigo-700',
  AWAITING_ENGINEER: 'border-indigo-200 bg-indigo-50 text-indigo-700',
  ACKNOWLEDGED: 'border-violet-200 bg-violet-50 text-violet-700',
  RESOLVED: 'border-emerald-200 bg-emerald-50 text-emerald-700',
  AUTO_CLOSED: 'border-emerald-200 bg-emerald-50 text-emerald-700',
  ESCALATED: 'border-rose-200 bg-rose-50 text-rose-700',
};

const ROLE_STYLES: Record<Role, string> = {
  ADMIN: 'border-slate-300 bg-slate-900 text-white',
  ENGINEER: 'border-blue-200 bg-blue-50 text-blue-800',
  VIEWER: 'border-slate-200 bg-slate-100 text-slate-700',
};

export function SeverityBadge({ severity }: { severity: Severity | string }) {
  const style = SEVERITY_STYLES[severity as Severity] ?? 'border-slate-200 bg-slate-100 text-slate-700';
  return <span className={cn(badgeBase, style)}>{severity}</span>;
}

export function StatusBadge({ status }: { status: IncidentStatus | string }) {
  const style = STATUS_STYLES[status as IncidentStatus] ?? 'border-slate-200 bg-slate-100 text-slate-700';
  return <span className={cn(badgeBase, style)}>{status}</span>;
}

export function RoleBadge({ role }: { role: Role | string }) {
  const style = ROLE_STYLES[role as Role] ?? 'border-slate-200 bg-slate-100 text-slate-700';
  return <span className={cn(badgeBase, style)}>{role}</span>;
}

export function DeliveryStatusBadge({ status }: { status: string }) {
  if (status === 'DELIVERED') {
    return <span className={cn(badgeBase, 'border-emerald-200 bg-emerald-50 text-emerald-700')}>DELIVERED</span>;
  }
  if (status === 'LOGGED_DEV_ONLY') {
    return (
      <span className={cn(badgeBase, 'border-slate-300 bg-slate-100 text-slate-700')}>
        LOGGED (DEV ONLY)
      </span>
    );
  }
  return <span className={cn(badgeBase, 'border-rose-200 bg-rose-50 text-rose-700')}>{status}</span>;
}

export function RiskBadge({ risk }: { risk: string }) {
  const upper = risk.toUpperCase();
  if (upper === 'HIGH') {
    return <span className={cn(badgeBase, 'border-rose-200 bg-rose-50 text-rose-700')}>HIGH RISK</span>;
  }
  if (upper === 'MEDIUM') {
    return <span className={cn(badgeBase, 'border-amber-200 bg-amber-50 text-amber-800')}>MEDIUM RISK</span>;
  }
  return <span className={cn(badgeBase, 'border-emerald-200 bg-emerald-50 text-emerald-700')}>LOW RISK</span>;
}

export function ResourceHealthBadge({ health }: { health: string }) {
  const upper = health.toUpperCase();
  if (upper === 'UP' || upper === 'HEALTHY') {
    return <span className={cn(badgeBase, 'border-emerald-200 bg-emerald-50 text-emerald-700')}>{upper}</span>;
  }
  if (upper === 'DEGRADED' || upper === 'WARNING') {
    return <span className={cn(badgeBase, 'border-amber-200 bg-amber-50 text-amber-800')}>{upper}</span>;
  }
  if (upper === 'DOWN' || upper === 'CRITICAL') {
    return <span className={cn(badgeBase, 'border-red-200 bg-red-50 text-red-700')}>{upper}</span>;
  }
  return <span className={cn(badgeBase, 'border-slate-200 bg-slate-100 text-slate-700')}>{upper}</span>;
}
