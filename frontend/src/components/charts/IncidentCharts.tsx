import {
  Bar,
  BarChart,
  CartesianGrid,
  Cell,
  ResponsiveContainer,
  Tooltip,
  XAxis,
  YAxis,
} from 'recharts';
import type { IncidentSummaryItem } from '@/types/api';

const STATUS_COLORS: Record<string, string> = {
  NEW: '#2563EB',
  ANALYZING: '#0284C7',
  RECOMMENDATION_READY: '#4F46E5',
  AWAITING_ENGINEER: '#6366F1',
  ACKNOWLEDGED: '#7C3AED',
  ESCALATED: '#E11D48',
  RESOLVED: '#059669',
  AUTO_CLOSED: '#10B981',
};

const SHORT_STATUS_LABELS: Record<string, string> = {
  NEW: 'NEW',
  ANALYZING: 'ANALYZING',
  RECOMMENDATION_READY: 'REC READY',
  AWAITING_ENGINEER: 'AWAITING',
  ACKNOWLEDGED: 'ACKED',
  ESCALATED: 'ESCALATED',
  RESOLVED: 'RESOLVED',
  AUTO_CLOSED: 'AUTO CLOSED',
};

export function IncidentStatusChart({ byStatus }: { byStatus: Record<string, number> }) {
  const data = Object.entries(byStatus).map(([status, count]) => ({
    status,
    label: SHORT_STATUS_LABELS[status] ?? status,
    count,
    fill: STATUS_COLORS[status] ?? '#475569',
  }));

  return (
    <div className="h-56 w-full" aria-label="Incident status distribution chart">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 4 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
          <XAxis
            dataKey="label"
            tick={{ fontSize: 10, fill: '#64748B' }}
            axisLine={{ stroke: '#CBD5E1' }}
            tickLine={false}
          />
          <YAxis
            allowDecimals={false}
            tick={{ fontSize: 11, fill: '#64748B' }}
            axisLine={false}
            tickLine={false}
          />
          <Tooltip
            contentStyle={{
              fontSize: '12px',
              borderRadius: '6px',
              borderColor: '#E2E8F0',
              boxShadow: 'none',
            }}
          />
          <Bar dataKey="count" name="Incidents" radius={[3, 3, 0, 0]} maxBarSize={36}>
            {data.map((entry) => (
              <Cell key={entry.status} fill={entry.fill} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}

export function IncidentSeverityChart({ items }: { items: IncidentSummaryItem[] }) {
  const counts: Record<string, number> = {
    CRITICAL: 0,
    HIGH: 0,
    MEDIUM: 0,
    LOW: 0,
  };
  for (const item of items) {
    counts[item.severity] = (counts[item.severity] ?? 0) + 1;
  }

  const palette: Record<string, string> = {
    CRITICAL: '#DC2626',
    HIGH: '#D97706',
    MEDIUM: '#0284C7',
    LOW: '#64748B',
  };

  const data = Object.entries(counts).map(([severity, count]) => ({
    severity,
    count,
    fill: palette[severity] ?? '#64748B',
  }));

  return (
    <div className="h-56 w-full" aria-label="Recent incident severity distribution">
      <ResponsiveContainer width="100%" height="100%">
        <BarChart data={data} margin={{ top: 8, right: 12, left: -16, bottom: 4 }}>
          <CartesianGrid strokeDasharray="3 3" stroke="#E2E8F0" vertical={false} />
          <XAxis
            dataKey="severity"
            tick={{ fontSize: 11, fill: '#64748B' }}
            axisLine={{ stroke: '#CBD5E1' }}
            tickLine={false}
          />
          <YAxis
            allowDecimals={false}
            tick={{ fontSize: 11, fill: '#64748B' }}
            axisLine={false}
            tickLine={false}
          />
          <Tooltip
            contentStyle={{
              fontSize: '12px',
              borderRadius: '6px',
              borderColor: '#E2E8F0',
              boxShadow: 'none',
            }}
          />
          <Bar dataKey="count" name="Incidents" radius={[3, 3, 0, 0]} maxBarSize={44}>
            {data.map((entry) => (
              <Cell key={entry.severity} fill={entry.fill} />
            ))}
          </Bar>
        </BarChart>
      </ResponsiveContainer>
    </div>
  );
}
