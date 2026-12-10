import { Link } from 'react-router-dom';
import { RefreshCw } from 'lucide-react';
import { useIncidentSummary, useIncidents } from '@/hooks/useIncidents';
import { useResources } from '@/hooks/useResources';
import { usePlaybooks } from '@/hooks/usePlaybooks';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { IncidentSeverityChart, IncidentStatusChart } from '@/components/charts/IncidentCharts';
import { ResourceHealthBadge, SeverityBadge, StatusBadge } from '@/components/shared/Badges';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import { formatRelativeTime, formatUtcTimestamp } from '@/utils/format';

export function OverviewPage() {
  const summaryQuery = useIncidentSummary();
  const recentQuery = useIncidents({ page: 0, size: 10 });
  const resourcesQuery = useResources();
  const playbooksQuery = usePlaybooks();

  const summary = summaryQuery.data;
  const recentItems = recentQuery.data?.items ?? [];
  const resources = resourcesQuery.data ?? [];
  const healthyResources = resources.filter((r) => r.healthStatus.toUpperCase() === 'UP').length;

  const readyOrAwaiting =
    (summary?.byStatus?.RECOMMENDATION_READY ?? 0) + (summary?.awaitingEngineer ?? 0);

  const handleRefreshAll = () => {
    void summaryQuery.refetch();
    void recentQuery.refetch();
    void resourcesQuery.refetch();
    void playbooksQuery.refetch();
  };

  return (
    <div className="space-y-5">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-950">
            Operations Overview
          </h1>
          <p className="text-xs text-slate-500">
            Real-time incident pipeline status, AI triage throughput, and monitored fleet health.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={handleRefreshAll}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      {summaryQuery.isError ? (
        <ErrorState
          title="Failed to load incident summary KPIs"
          error={summaryQuery.error}
          onRetry={() => void summaryQuery.refetch()}
        />
      ) : null}

      {/* KPI Strip */}
      {summaryQuery.isLoading ? (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
          {Array.from({ length: 6 }).map((_, i) => (
            <div key={i} className="h-20 animate-pulse rounded-md border border-slate-200 bg-white" />
          ))}
        </div>
      ) : summary ? (
        <div className="grid grid-cols-2 gap-3 sm:grid-cols-3 lg:grid-cols-6">
          <KpiTile label="Monitored Resources" value={resources.length} sub={`${healthyResources} UP`} />
          <KpiTile
            label="Active Incidents"
            value={summary.totalOpen}
            tone={summary.totalOpen > 0 ? 'warn' : 'ok'}
          />
          <KpiTile
            label="Critical Open"
            value={summary.criticalOpen}
            tone={summary.criticalOpen > 0 ? 'danger' : 'ok'}
          />
          <KpiTile label="AI Ready / Awaiting" value={readyOrAwaiting} sub={`${summary.analyzing} analyzing`} />
          <KpiTile
            label="Escalated"
            value={summary.escalated}
            tone={summary.escalated > 0 ? 'danger' : 'neutral'}
          />
          <KpiTile
            label="Resolved + Auto-Closed"
            value={summary.resolvedToday + summary.autoClosedToday}
            sub={`${summary.resolvedToday} manual / ${summary.autoClosedToday} auto`}
            tone="ok"
          />
        </div>
      ) : null}

      {/* Charts & AI Pipeline Summary */}
      <div className="grid gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader
            title="Incident Lifecycle Distribution"
            subtitle="Live breakdown across Cassandra status buckets (today UTC)"
          />
          <CardBody>
            {summaryQuery.isLoading ? (
              <LoadingState rows={4} />
            ) : summary ? (
              <IncidentStatusChart byStatus={summary.byStatus} />
            ) : null}
          </CardBody>
        </Card>

        <Card>
          <CardHeader
            title="Recent Severity Mix"
            subtitle={`Latest ${recentItems.length} incidents returned`}
          />
          <CardBody>
            {recentQuery.isLoading ? (
              <LoadingState rows={4} />
            ) : (
              <IncidentSeverityChart items={recentItems} />
            )}
          </CardBody>
        </Card>
      </div>

      {/* Recent Activity & Resource Health */}
      <div className="grid gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader
            title="Recent Incident Activity"
            subtitle="Most recent alerts normalized from Alertmanager"
            action={
              <Link
                to="/incidents"
                className="text-xs font-medium text-blue-600 hover:text-blue-700 hover:underline"
              >
                View all incidents →
              </Link>
            }
          />
          <div className="overflow-x-auto">
            {recentQuery.isLoading ? (
              <LoadingState rows={5} />
            ) : recentQuery.isError ? (
              <div className="p-4">
                <ErrorState
                  title="Unable to fetch recent incidents"
                  error={recentQuery.error}
                  onRetry={() => void recentQuery.refetch()}
                />
              </div>
            ) : recentItems.length === 0 ? (
              <div className="p-4">
                <EmptyState
                  title="No incidents recorded yet"
                  description="All monitored infrastructure probes are currently healthy with zero recent alerts."
                />
              </div>
            ) : (
              <table className="w-full border-collapse text-left text-[13px]">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-medium uppercase tracking-wider text-slate-500">
                    <th className="px-4 py-2">Incident</th>
                    <th className="px-3 py-2">Severity</th>
                    <th className="px-3 py-2">Status</th>
                    <th className="px-3 py-2">Resource</th>
                    <th className="px-4 py-2 text-right">Detected</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {recentItems.map((item) => (
                    <tr key={item.incidentId} className="hover:bg-slate-50/80">
                      <td className="px-4 py-2.5">
                        <Link
                          to={`/incidents/${encodeURIComponent(item.incidentId)}`}
                          className="font-mono text-xs font-medium text-blue-700 hover:underline"
                        >
                          {item.incidentId}
                        </Link>
                        <p className="max-w-xs truncate text-xs text-slate-700">{item.title}</p>
                      </td>
                      <td className="px-3 py-2.5">
                        <SeverityBadge severity={item.severity} />
                      </td>
                      <td className="px-3 py-2.5">
                        <StatusBadge status={item.status} />
                      </td>
                      <td className="px-3 py-2.5 font-mono text-xs text-slate-700">
                        {item.resourceId}
                      </td>
                      <td
                        className="px-4 py-2.5 text-right text-xs text-slate-500 tabular-nums"
                        title={formatUtcTimestamp(item.detectedAt)}
                      >
                        {formatRelativeTime(item.detectedAt)}
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            )}
          </div>
        </Card>

        <Card>
          <CardHeader
            title="Monitored Infrastructure & Playbooks"
            subtitle={`${playbooksQuery.data?.length ?? 0} deterministic playbooks loaded`}
            action={
              <Link
                to="/resources"
                className="text-xs font-medium text-blue-600 hover:text-blue-700 hover:underline"
              >
                Manage →
              </Link>
            }
          />
          <CardBody className="space-y-2.5">
            {resourcesQuery.isLoading ? (
              <LoadingState rows={4} />
            ) : resourcesQuery.isError ? (
              <ErrorState
                title="Unable to load resources"
                error={resourcesQuery.error}
                onRetry={() => void resourcesQuery.refetch()}
              />
            ) : resources.length === 0 ? (
              <EmptyState
                title="No registered resources"
                description="Register monitored infrastructure targets under Resources to assign primary engineers."
              />
            ) : (
              resources.slice(0, 6).map((res) => (
                <div
                  key={res.resourceId}
                  className="flex items-center justify-between gap-2 rounded border border-slate-200 px-3 py-2"
                >
                  <div className="min-w-0">
                    <p className="truncate text-xs font-medium text-slate-900">{res.name}</p>
                    <p className="truncate font-mono text-[11px] text-slate-500">
                      {res.resourceId} · {res.environment}
                    </p>
                  </div>
                  <ResourceHealthBadge health={res.healthStatus} />
                </div>
              ))
            )}
          </CardBody>
        </Card>
      </div>
    </div>
  );
}

function KpiTile({
  label,
  value,
  sub,
  tone = 'neutral',
}: {
  label: string;
  value: number;
  sub?: string;
  tone?: 'neutral' | 'ok' | 'warn' | 'danger';
}) {
  const accent =
    tone === 'danger'
      ? 'text-red-700'
      : tone === 'warn'
        ? 'text-amber-700'
        : tone === 'ok'
          ? 'text-emerald-700'
          : 'text-slate-950';

  return (
    <div className="rounded-md border border-slate-200 bg-white px-3.5 py-3">
      <p className="text-[11px] font-medium uppercase tracking-wider text-slate-500">{label}</p>
      <p className={`mt-1 text-2xl font-semibold tabular-nums ${accent}`}>{value}</p>
      {sub ? <p className="mt-0.5 text-[11px] text-slate-500 tabular-nums">{sub}</p> : null}
    </div>
  );
}
