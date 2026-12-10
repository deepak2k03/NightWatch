import { useMemo, useState } from 'react';
import { Link } from 'react-router-dom';
import { RefreshCw } from 'lucide-react';
import { useAuditLogs } from '@/hooks/useOperations';
import { Button } from '@/components/ui/Button';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Input, Select } from '@/components/ui/FormControls';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import { formatUtcTimestamp } from '@/utils/format';

export function AuditLogsPage() {
  const todayUtc = new Date().toISOString().slice(0, 10);
  const [date, setDate] = useState(todayUtc);
  const [limit, setLimit] = useState(50);
  const [eventFilter, setEventFilter] = useState('');

  const query = useAuditLogs(date, limit, true);

  const filtered = useMemo(() => {
    const items = query.data ?? [];
    const term = eventFilter.trim().toLowerCase();
    if (!term) return items;
    return items.filter(
      (row) =>
        row.eventType.toLowerCase().includes(term) ||
        row.actor.toLowerCase().includes(term) ||
        row.incidentId.toLowerCase().includes(term) ||
        row.details.toLowerCase().includes(term),
    );
  }, [query.data, eventFilter]);

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-950">Audit Logs</h1>
          <p className="text-xs text-slate-500">
            Daily Cassandra audit partitions covering incident lifecycle transitions, AI outcomes,
            notifications, and administrative actions.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={() => void query.refetch()}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      <Card className="p-3">
        <div className="grid gap-2.5 sm:grid-cols-3">
          <div>
            <label htmlFor="audit-date" className="block text-[11px] font-medium text-slate-600">
              UTC Partition Date
            </label>
            <Input
              id="audit-date"
              type="date"
              value={date}
              onChange={(e) => setDate(e.target.value)}
              className="mt-1"
            />
          </div>
          <div>
            <label htmlFor="audit-limit" className="block text-[11px] font-medium text-slate-600">
              Row Limit
            </label>
            <Select
              id="audit-limit"
              value={String(limit)}
              onChange={(e) => setLimit(Number(e.target.value))}
              className="mt-1"
            >
              <option value="25">25 rows</option>
              <option value="50">50 rows</option>
              <option value="100">100 rows</option>
            </Select>
          </div>
          <div>
            <label htmlFor="audit-filter" className="block text-[11px] font-medium text-slate-600">
              Filter by Event, Actor, or Subject
            </label>
            <Input
              id="audit-filter"
              placeholder="e.g. USER_LOGIN, NOTIFICATION_, INC-"
              value={eventFilter}
              onChange={(e) => setEventFilter(e.target.value)}
              className="mt-1"
            />
          </div>
        </div>
      </Card>

      <Card>
        <CardHeader
          title={`Events for ${date} (UTC)`}
          subtitle={`${filtered.length} matching audit event(s)`}
        />
        <CardBody className="p-0">
          {query.isLoading ? (
            <LoadingState rows={7} />
          ) : query.isError ? (
            <div className="p-4">
              <ErrorState
                title="Unable to query audit logs"
                error={query.error}
                onRetry={() => void query.refetch()}
              />
            </div>
          ) : filtered.length === 0 ? (
            <div className="p-4">
              <EmptyState
                title="No audit events found"
                description={`No events matched filters in bucket ${date}.`}
              />
            </div>
          ) : (
            <div className="overflow-x-auto">
              <table className="w-full border-collapse text-left text-[13px]">
                <thead>
                  <tr className="border-b border-slate-200 bg-slate-50 text-[11px] font-medium uppercase tracking-wider text-slate-500">
                    <th className="px-4 py-2.5">Timestamp</th>
                    <th className="px-3 py-2.5">Event Type</th>
                    <th className="px-3 py-2.5">Subject ID</th>
                    <th className="px-3 py-2.5">Actor</th>
                    <th className="px-4 py-2.5">Details</th>
                  </tr>
                </thead>
                <tbody className="divide-y divide-slate-100">
                  {filtered.map((ev) => (
                    <tr key={ev.eventId} className="hover:bg-slate-50/80">
                      <td className="whitespace-nowrap px-4 py-2 font-mono text-[11px] text-slate-500 tabular-nums">
                        {formatUtcTimestamp(ev.eventTime)}
                      </td>
                      <td className="whitespace-nowrap px-3 py-2 font-mono text-xs font-semibold text-slate-900">
                        {ev.eventType}
                      </td>
                      <td className="whitespace-nowrap px-3 py-2 font-mono text-xs">
                        {ev.incidentId.startsWith('INC-') ? (
                          <Link
                            to={`/incidents/${encodeURIComponent(ev.incidentId)}`}
                            className="text-blue-700 hover:underline"
                          >
                            {ev.incidentId}
                          </Link>
                        ) : (
                          <span className="text-slate-700">{ev.incidentId}</span>
                        )}
                      </td>
                      <td className="whitespace-nowrap px-3 py-2 font-mono text-xs text-slate-600">
                        {ev.actor}
                      </td>
                      <td className="px-4 py-2 text-xs text-slate-700">{ev.details}</td>
                    </tr>
                  ))}
                </tbody>
              </table>
            </div>
          )}
        </CardBody>
      </Card>
    </div>
  );
}
