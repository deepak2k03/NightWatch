import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { ArrowUpDown, RefreshCw, Search } from 'lucide-react';
import { useIncidents } from '@/hooks/useIncidents';
import { Card } from '@/components/ui/Card';
import { Button } from '@/components/ui/Button';
import { Input, Select } from '@/components/ui/FormControls';
import { SeverityBadge, StatusBadge } from '@/components/shared/Badges';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import type { IncidentStatus, Severity } from '@/types/api';
import { formatRelativeTime, formatUtcTimestamp } from '@/utils/format';

const STATUS_OPTIONS: IncidentStatus[] = [
  'NEW',
  'ANALYZING',
  'RECOMMENDATION_READY',
  'AWAITING_ENGINEER',
  'ACKNOWLEDGED',
  'ESCALATED',
  'RESOLVED',
  'AUTO_CLOSED',
];

const SEVERITY_OPTIONS: Severity[] = ['CRITICAL', 'HIGH', 'MEDIUM', 'LOW'];

type SortField = 'detectedAt' | 'severity' | 'status';

const SEVERITY_RANK: Record<Severity, number> = {
  CRITICAL: 4,
  HIGH: 3,
  MEDIUM: 2,
  LOW: 1,
};

export function IncidentsPage() {
  const [search, setSearch] = useState('');
  const [status, setStatus] = useState<IncidentStatus | ''>('');
  const [severity, setSeverity] = useState<Severity | ''>('');
  const [resourceId, setResourceId] = useState('');
  const [page, setPage] = useState(0);
  const [sortField, setSortField] = useState<SortField>('detectedAt');
  const [sortAsc, setSortAsc] = useState(false);

  const query = useIncidents({
    search: search.trim() || undefined,
    status,
    severity,
    resourceId: resourceId.trim() || undefined,
    page,
    size: 20,
  });

  const sortedItems = useMemo(() => {
    const raw = query.data?.items ?? [];
    return [...raw].sort((a, b) => {
      let cmp = 0;
      if (sortField === 'detectedAt') {
        cmp = new Date(a.detectedAt).getTime() - new Date(b.detectedAt).getTime();
      } else if (sortField === 'severity') {
        cmp = SEVERITY_RANK[a.severity] - SEVERITY_RANK[b.severity];
      } else {
        cmp = a.status.localeCompare(b.status);
      }
      return sortAsc ? cmp : -cmp;
    });
  }, [query.data?.items, sortField, sortAsc]);

  const toggleSort = (field: SortField) => {
    if (sortField === field) {
      setSortAsc((prev) => !prev);
    } else {
      setSortField(field);
      setSortAsc(false);
    }
  };

  const resetFilters = () => {
    setSearch('');
    setStatus('');
    setSeverity('');
    setResourceId('');
    setPage(0);
  };

  const pageData = query.data;

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-950">Incidents</h1>
          <p className="text-xs text-slate-500">
            Search, filter, and investigate active and historical infrastructure incidents.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={() => void query.refetch()}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      {/* Filter Bar */}
      <Card className="p-3">
        <div className="grid gap-2.5 sm:grid-cols-2 lg:grid-cols-5">
          <div className="relative lg:col-span-2">
            <Search className="pointer-events-none absolute top-2.5 left-2.5 h-3.5 w-3.5 text-slate-400" />
            <Input
              aria-label="Search incidents"
              placeholder="Search by incident ID, title, or type…"
              value={search}
              onChange={(e) => {
                setSearch(e.target.value);
                setPage(0);
              }}
              className="pl-8"
            />
          </div>

          <Select
            aria-label="Filter by status"
            value={status}
            onChange={(e) => {
              setStatus(e.target.value as IncidentStatus | '');
              setPage(0);
            }}
          >
            <option value="">All statuses</option>
            {STATUS_OPTIONS.map((opt) => (
              <option key={opt} value={opt}>
                {opt}
              </option>
            ))}
          </Select>

          <Select
            aria-label="Filter by severity"
            value={severity}
            onChange={(e) => {
              setSeverity(e.target.value as Severity | '');
              setPage(0);
            }}
          >
            <option value="">All severities</option>
            {SEVERITY_OPTIONS.map((opt) => (
              <option key={opt} value={opt}>
                {opt}
              </option>
            ))}
          </Select>

          <div className="flex gap-2">
            <Input
              aria-label="Filter by resource ID"
              placeholder="Resource ID (e.g. demo-nginx)"
              value={resourceId}
              onChange={(e) => {
                setResourceId(e.target.value);
                setPage(0);
              }}
            />
            {(search || status || severity || resourceId) && (
              <Button variant="ghost" size="sm" onClick={resetFilters}>
                Clear
              </Button>
            )}
          </div>
        </div>
      </Card>

      <Card>
        {query.isLoading ? (
          <LoadingState rows={7} label="Loading incidents…" />
        ) : query.isError ? (
          <div className="p-4">
            <ErrorState
              title="Failed to load incidents"
              error={query.error}
              onRetry={() => void query.refetch()}
            />
          </div>
        ) : sortedItems.length === 0 ? (
          <div className="p-4">
            <EmptyState
              title="No matching incidents"
              description="No incidents matched the selected status, severity, or search filters."
              action={
                (search || status || severity || resourceId) ? (
                  <Button variant="secondary" size="sm" onClick={resetFilters}>
                    Reset filters
                  </Button>
                ) : undefined
              }
            />
          </div>
        ) : (
          <>
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-[13px]">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-medium uppercase tracking-wider text-slate-500">
                    <th className="px-4 py-2.5">Incident ID &amp; Summary</th>
                    <th className="px-3 py-2.5">
                      <button
                        type="button"
                        onClick={() => toggleSort('severity')}
                        className="inline-flex items-center gap-1 hover:text-slate-900"
                      >
                        Severity <ArrowUpDown className="h-3 w-3" />
                      </button>
                    </th>
                    <th className="px-3 py-2.5">
                      <button
                        type="button"
                        onClick={() => toggleSort('status')}
                        className="inline-flex items-center gap-1 hover:text-slate-900"
                      >
                        Status <ArrowUpDown className="h-3 w-3" />
                      </button>
                    </th>
                    <th className="px-3 py-2.5">Resource</th>
                    <th className="px-3 py-2.5">Assignee</th>
                    <th className="px-4 py-2.5 text-right">
                      <button
                        type="button"
                        onClick={() => toggleSort('detectedAt')}
                        className="inline-flex items-center gap-1 hover:text-slate-900"
                      >
                        Detected <ArrowUpDown className="h-3 w-3" />
                      </button>
                    </th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {sortedItems.map((inc) => (
                    <tr key={inc.incidentId} className="hover:bg-slate-50/80">
                      <td className="px-4 py-2.5">
                        <Link
                          to={`/incidents/${encodeURIComponent(inc.incidentId)}`}
                          className="font-mono text-xs font-semibold text-blue-700 hover:underline"
                        >
                          {inc.incidentId}
                        </Link>
                        <p className="max-w-md truncate text-xs text-slate-700">{inc.title}</p>
                        <p className="font-mono text-[11px] text-slate-400">{inc.incidentType}</p>
                      </td>
                      <td className="px-3 py-2.5">
                        <SeverityBadge severity={inc.severity} />
                      </td>
                      <td className="px-3 py-2.5">
                        <StatusBadge status={inc.status} />
                      </td>
                      <td className="px-3 py-2.5 font-mono text-xs text-slate-700">
                        {inc.resourceId}
                      </td>
                      <td className="px-3 py-2.5 font-mono text-xs text-slate-600">
                        {inc.assignedEngineerId ?? 'Unassigned'}
                      </td>
                      <td className="px-4 py-2.5 text-right tabular-nums">
                        <span className="block text-xs text-slate-700">
                          {formatRelativeTime(inc.detectedAt)}
                        </span>
                        <span className="block font-mono text-[10px] text-slate-400">
                          {formatUtcTimestamp(inc.detectedAt)}
                        </span>
                      </td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>

            {pageData ? (
              <div className="flex items-center justify-between border-t border-slate-200 px-4 py-2.5 text-xs text-slate-600">
                <span className="tabular-nums">
                  Showing page {pageData.page + 1} of {Math.max(1, pageData.totalPages)} (
                  {pageData.totalElements} total)
                </span>
                <div className="flex gap-2">
                  <Button
                    variant="secondary"
                    size="sm"
                    disabled={page === 0}
                    onClick={() => setPage((p) => Math.max(0, p - 1))}
                  >
                    Previous
                  </Button>
                  <Button
                    variant="secondary"
                    size="sm"
                    disabled={page + 1 >= pageData.totalPages}
                    onClick={() => setPage((p) => p + 1)}
                  >
                    Next
                  </Button>
                </div>
              </div>
            ) : null}
          </>
        )}
      </Card>
    </div>
  );
}
