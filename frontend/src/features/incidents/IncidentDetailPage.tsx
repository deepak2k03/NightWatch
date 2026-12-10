import { useMemo, useState, type FormEvent } from 'react';
import { Link, useParams } from 'react-router-dom';
import {
  AlertCircle,
  ArrowLeft,
  Bell,
  BookOpen,
  CheckCircle2,
  Clock,
  Cpu,
  ShieldAlert,
  UserCheck,
} from 'lucide-react';
import { useAuth } from '@/hooks/AuthContext';
import {
  useAcknowledgeIncident,
  useIncidentDetail,
  useResolveIncident,
} from '@/hooks/useIncidents';
import { usePlaybook } from '@/hooks/usePlaybooks';
import { useUsers } from '@/hooks/useUsers';
import { Button } from '@/components/ui/Button';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { Textarea } from '@/components/ui/FormControls';
import { Modal } from '@/components/ui/Modal';
import {
  DeliveryStatusBadge,
  RiskBadge,
  SeverityBadge,
  StatusBadge,
} from '@/components/shared/Badges';
import { MarkdownBlock } from '@/components/shared/MarkdownBlock';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import { ApiClientError } from '@/services/apiClient';
import { formatUtcTimestamp, parseRecommendationSteps } from '@/utils/format';

export function IncidentDetailPage() {
  const { incidentId } = useParams<{ incidentId: string }>();
  const { hasRole } = useAuth();
  const canOperate = hasRole('ADMIN', 'ENGINEER');

  const detailQuery = useIncidentDetail(incidentId);
  const incident = detailQuery.data?.incident;
  const playbookQuery = usePlaybook(incident?.playbookId);
  const usersQuery = useUsers(hasRole('ADMIN', 'ENGINEER'));

  const ackMutation = useAcknowledgeIncident(incidentId ?? '');
  const resolveMutation = useResolveIncident(incidentId ?? '');

  const [ackModalOpen, setAckModalOpen] = useState(false);
  const [ackNote, setAckNote] = useState('');
  const [resolveModalOpen, setResolveModalOpen] = useState(false);
  const [resolutionSummary, setResolutionSummary] = useState('');
  const [actionError, setActionError] = useState<string | null>(null);
  const [showPlaybookBody, setShowPlaybookBody] = useState(false);

  const assigneeLabel = useMemo(() => {
    if (!incident?.assignedEngineerId) return 'Unassigned';
    const match = usersQuery.data?.find((u) => u.userId === incident.assignedEngineerId);
    return match ? `${match.fullName} (${match.email})` : incident.assignedEngineerId;
  }, [incident?.assignedEngineerId, usersQuery.data]);

  if (detailQuery.isLoading) {
    return <LoadingState rows={8} label="Loading incident investigation detail…" />;
  }

  if (detailQuery.isError || !detailQuery.data || !incident) {
    return (
      <div className="space-y-3">
        <Link to="/incidents" className="inline-flex items-center gap-1 text-xs text-blue-700 hover:underline">
          <ArrowLeft className="h-3.5 w-3.5" /> Back to incidents
        </Link>
        <ErrorState
          title="Unable to load incident details"
          error={detailQuery.error}
          onRetry={() => void detailQuery.refetch()}
        />
      </div>
    );
  }

  const { recommendations, timeline, notifications } = detailQuery.data;
  const latestRec = recommendations[0] ?? null;
  const parsedSteps = parseRecommendationSteps(latestRec?.recommendationsJson);

  const canAcknowledge =
    canOperate &&
    ['NEW', 'ANALYZING', 'RECOMMENDATION_READY', 'AWAITING_ENGINEER', 'ESCALATED'].includes(
      incident.status,
    );

  const canResolve =
    canOperate && !['RESOLVED', 'AUTO_CLOSED'].includes(incident.status);

  const submitAcknowledge = async (e: FormEvent) => {
    e.preventDefault();
    setActionError(null);
    try {
      await ackMutation.mutateAsync(ackNote.trim());
      setAckModalOpen(false);
      setAckNote('');
    } catch (err) {
      setActionError(err instanceof ApiClientError ? err.message : 'Failed to acknowledge incident');
    }
  };

  const submitResolve = async (e: FormEvent) => {
    e.preventDefault();
    setActionError(null);
    if (resolutionSummary.trim().length < 5) {
      setActionError('Resolution summary must be at least 5 characters.');
      return;
    }
    try {
      await resolveMutation.mutateAsync(resolutionSummary.trim());
      setResolveModalOpen(false);
      setResolutionSummary('');
    } catch (err) {
      setActionError(err instanceof ApiClientError ? err.message : 'Failed to resolve incident');
    }
  };

  return (
    <div className="space-y-4">
      {/* Header Bar */}
      <div className="flex flex-col justify-between gap-3 rounded-md border border-slate-200 bg-white p-4 sm:flex-row sm:items-start">
        <div className="space-y-1.5">
          <Link to="/incidents" className="inline-flex items-center gap-1 text-xs text-blue-700 hover:underline">
            <ArrowLeft className="h-3.5 w-3.5" /> Incidents
          </Link>
          <div className="flex flex-wrap items-center gap-2">
            <span className="font-mono text-sm font-semibold text-slate-900">
              {incident.incidentId}
            </span>
            <SeverityBadge severity={incident.severity} />
            <StatusBadge status={incident.status} />
            <span className="rounded border border-slate-200 bg-slate-50 px-1.5 py-0.5 font-mono text-[11px] text-slate-700">
              {incident.incidentType}
            </span>
          </div>
          <h1 className="text-lg font-semibold text-slate-950">{incident.title}</h1>
          <p className="text-xs text-slate-600">{incident.summary}</p>
        </div>

        {canOperate ? (
          <div className="flex shrink-0 flex-wrap gap-2">
            <Button
              variant="secondary"
              size="md"
              disabled={!canAcknowledge || ackMutation.isPending}
              onClick={() => {
                setActionError(null);
                setAckModalOpen(true);
              }}
            >
              <UserCheck className="h-3.5 w-3.5" />
              Acknowledge
            </Button>
            <Button
              variant="primary"
              size="md"
              disabled={!canResolve || resolveMutation.isPending}
              onClick={() => {
                setActionError(null);
                setResolveModalOpen(true);
              }}
            >
              <CheckCircle2 className="h-3.5 w-3.5" />
              Mark Resolved
            </Button>
          </div>
        ) : null}
      </div>

      {/* Top Evidence & Ownership Grid */}
      <div className="grid gap-4 lg:grid-cols-3">
        <Card>
          <CardHeader title="Metric Evidence & Thresholds" />
          <CardBody className="space-y-3 text-xs">
            <div className="grid grid-cols-2 gap-3 rounded border border-slate-200 bg-slate-50 p-3">
              <div>
                <p className="text-[10px] font-medium uppercase tracking-wider text-slate-500">
                  Observed Value
                </p>
                <p className="mt-0.5 font-mono text-base font-semibold text-slate-950 tabular-nums">
                  {incident.observedValue !== null ? incident.observedValue : '—'}{' '}
                  <span className="text-xs font-normal text-slate-500">{incident.unit ?? ''}</span>
                </p>
              </div>
              <div>
                <p className="text-[10px] font-medium uppercase tracking-wider text-slate-500">
                  Threshold
                </p>
                <p className="mt-0.5 font-mono text-base font-semibold text-slate-950 tabular-nums">
                  {incident.threshold !== null ? incident.threshold : '—'}{' '}
                  <span className="text-xs font-normal text-slate-500">{incident.unit ?? ''}</span>
                </p>
              </div>
            </div>

            <dl className="space-y-1.5">
              <MetaRow label="Resource" value={incident.resourceId} mono />
              <MetaRow label="Assigned Engineer" value={assigneeLabel} />
              <MetaRow label="Playbook ID" value={incident.playbookId ?? 'unmapped'} mono />
              <MetaRow label="Correlation ID" value={incident.correlationId || '—'} mono />
            </dl>
          </CardBody>
        </Card>

        <Card>
          <CardHeader title="Lifecycle Timestamps" />
          <CardBody>
            <dl className="space-y-1.5 text-xs">
              <MetaRow label="Detected At" value={formatUtcTimestamp(incident.detectedAt)} mono />
              <MetaRow label="Last Seen At" value={formatUtcTimestamp(incident.lastSeenAt)} mono />
              <MetaRow
                label="Acknowledged At"
                value={formatUtcTimestamp(incident.acknowledgedAt)}
                mono
              />
              <MetaRow label="Recovered At" value={formatUtcTimestamp(incident.recoveredAt)} mono />
              <MetaRow label="Resolved At" value={formatUtcTimestamp(incident.resolvedAt)} mono />
              <MetaRow label="Version (LWT)" value={`v${incident.version}`} mono />
            </dl>
            {incident.resolutionSummary ? (
              <div className="mt-3 rounded border border-emerald-200 bg-emerald-50 p-2.5 text-xs text-emerald-900">
                <span className="font-semibold">Resolution summary:</span> {incident.resolutionSummary}
              </div>
            ) : null}
          </CardBody>
        </Card>

        <Card>
          <CardHeader title="Alert Labels & Annotations" />
          <CardBody className="space-y-2 text-xs">
            {Object.keys(incident.labels ?? {}).length === 0 ? (
              <p className="text-slate-500">No raw alert labels attached.</p>
            ) : (
              <div className="flex flex-wrap gap-1.5">
                {Object.entries(incident.labels).map(([k, v]) => (
                  <span
                    key={k}
                    className="rounded border border-slate-200 bg-slate-50 px-1.5 py-0.5 font-mono text-[11px] text-slate-700"
                  >
                    {k}={v}
                  </span>
                ))}
              </div>
            )}
            {Object.keys(incident.annotations ?? {}).length > 0 ? (
              <div className="space-y-1 border-t border-slate-100 pt-2">
                {Object.entries(incident.annotations).map(([k, v]) => (
                  <p key={k} className="text-[11px] text-slate-600">
                    <span className="font-mono font-medium text-slate-800">{k}:</span> {v}
                  </p>
                ))}
              </div>
            ) : null}
          </CardBody>
        </Card>
      </div>

      {/* AI Recommendations & Retrieved Playbook */}
      <div className="grid gap-4 lg:grid-cols-3">
        <Card className="lg:col-span-2">
          <CardHeader
            title="AI Agent Analysis & Remediation Recommendations"
            subtitle={
              latestRec
                ? `Analysis ${latestRec.analysisId} · Model ${latestRec.modelUsed ?? 'unknown'} · Playbook ${latestRec.playbookId ?? 'none'} (${latestRec.playbookVersion ?? '—'})`
                : 'Awaiting LangGraph analysis result'
            }
            action={
              latestRec ? (
                <span className="inline-flex items-center gap-1 rounded border border-indigo-200 bg-indigo-50 px-2 py-0.5 text-[11px] font-medium text-indigo-800">
                  <Cpu className="h-3 w-3" />
                  {latestRec.requiresHumanIntervention
                    ? 'Human Approval Required'
                    : latestRec.status}
                </span>
              ) : null
            }
          />
          <CardBody>
            {!latestRec ? (
              <EmptyState
                title="AI analysis pending or not triggered"
                description="When the background processing lease invokes the Python LangGraph service, grounded recommendations will appear here."
              />
            ) : (
              <div className="space-y-4">
                {latestRec.errorReason ? (
                  <div className="flex items-start gap-2 rounded border border-rose-200 bg-rose-50 p-3 text-xs text-rose-900">
                    <ShieldAlert className="mt-0.5 h-4 w-4 shrink-0 text-rose-600" />
                    <div>
                      <p className="font-semibold">Automated AI Escalation Triggered</p>
                      <p className="mt-0.5 font-mono text-[11px]">{latestRec.errorReason}</p>
                    </div>
                  </div>
                ) : null}

                <p className="text-sm text-slate-800">{latestRec.summary}</p>

                <div className="grid gap-3 md:grid-cols-2">
                  <div className="rounded border border-slate-200 bg-slate-50/70 p-3">
                    <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-600">
                      Observed Facts
                    </p>
                    <ul className="mt-1.5 list-disc space-y-1 pl-4 text-xs text-slate-700">
                      {latestRec.observedFacts.map((fact, idx) => (
                        <li key={idx}>{fact}</li>
                      ))}
                    </ul>
                  </div>

                  <div className="rounded border border-slate-200 bg-slate-50/70 p-3">
                    <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-600">
                      Possible Causes
                    </p>
                    <ul className="mt-1.5 list-disc space-y-1 pl-4 text-xs text-slate-700">
                      {latestRec.possibleCauses.map((cause, idx) => (
                        <li key={idx}>{cause}</li>
                      ))}
                    </ul>
                  </div>
                </div>

                <div className="space-y-2">
                  <p className="text-[11px] font-semibold uppercase tracking-wider text-slate-600">
                    Recommended Action Steps
                  </p>
                  {parsedSteps.length === 0 ? (
                    <p className="text-xs text-slate-500">No structured steps returned.</p>
                  ) : (
                    parsedSteps.map((step) => (
                      <div
                        key={step.step}
                        className="rounded border border-slate-200 bg-white p-3"
                      >
                        <div className="flex flex-wrap items-center justify-between gap-2">
                          <span className="text-xs font-semibold text-slate-900">
                            Step {step.step}: {step.action}
                          </span>
                          <RiskBadge risk={step.risk} />
                        </div>
                        {step.reason ? (
                          <p className="mt-1 text-xs text-slate-600">{step.reason}</p>
                        ) : null}
                      </div>
                    ))
                  )}
                </div>
              </div>
            )}
          </CardBody>
        </Card>

        {/* Playbook Reference */}
        <Card>
          <CardHeader
            title="Retrieved Playbook"
            subtitle={
              playbookQuery.data
                ? `${playbookQuery.data.title} · v${playbookQuery.data.version}`
                : incident.playbookId ?? 'No mapped playbook'
            }
            action={
              playbookQuery.data ? (
                <Button
                  variant="ghost"
                  size="sm"
                  onClick={() => setShowPlaybookBody((prev) => !prev)}
                >
                  <BookOpen className="h-3.5 w-3.5" />
                  {showPlaybookBody ? 'Collapse' : 'Inspect'}
                </Button>
              ) : null
            }
          />
          <CardBody>
            {!incident.playbookId ? (
              <p className="text-xs text-slate-500">No deterministic playbook mapped for this incident.</p>
            ) : playbookQuery.isLoading ? (
              <LoadingState rows={3} />
            ) : playbookQuery.isError ? (
              <ErrorState
                title="Unable to load playbook"
                error={playbookQuery.error}
                onRetry={() => void playbookQuery.refetch()}
              />
            ) : playbookQuery.data ? (
              <div className="space-y-2.5">
                <div className="flex flex-wrap gap-1.5">
                  <span className="rounded border border-slate-200 bg-slate-100 px-1.5 py-0.5 font-mono text-[11px] text-slate-700">
                    id={playbookQuery.data.id}
                  </span>
                  <span className="rounded border border-slate-200 bg-slate-100 px-1.5 py-0.5 font-mono text-[11px] text-slate-700">
                    {playbookQuery.data.category}
                  </span>
                </div>
                <div className="max-h-96 overflow-y-auto rounded border border-slate-200 bg-slate-50 p-3">
                  <MarkdownBlock
                    content={
                      showPlaybookBody
                        ? playbookQuery.data.markdownContent
                        : playbookQuery.data.markdownContent.split(/\r?\n/).slice(0, 22).join('\n')
                    }
                  />
                </div>
              </div>
            ) : null}
          </CardBody>
        </Card>
      </div>

      {/* Notification Delivery History & Chronological Timeline */}
      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader
            title="Notification Delivery Status"
            subtitle={`${notifications.length} notification record(s)`}
          />
          <CardBody>
            {notifications.length === 0 ? (
              <EmptyState
                title="No notifications sent yet"
                description="Notification dispatch records appear once recommendations are ready or escalated."
              />
            ) : (
              <div className="space-y-2">
                {notifications.map((n) => (
                  <div
                    key={n.notificationId}
                    className="rounded border border-slate-200 p-3 text-xs"
                  >
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 font-medium text-slate-900">
                        <Bell className="h-3.5 w-3.5 text-slate-400" />
                        {n.channel.toUpperCase()} → <span className="font-mono">{n.recipient}</span>
                      </span>
                      <DeliveryStatusBadge status={n.deliveryStatus} />
                    </div>
                    <p className="mt-1 font-mono text-[11px] text-slate-500">
                      {formatUtcTimestamp(n.createdAt)} · attempts={n.attemptCount}
                      {n.providerMessageId ? ` · msgId=${n.providerMessageId}` : ''}
                    </p>
                    {n.errorMessage ? (
                      <p className="mt-1 flex items-center gap-1 text-[11px] text-rose-700">
                        <AlertCircle className="h-3 w-3" /> {n.errorMessage}
                      </p>
                    ) : null}
                  </div>
                ))}
              </div>
            )}
          </CardBody>
        </Card>

        <Card>
          <CardHeader
            title="Incident Audit Timeline"
            subtitle="Immutable chronological state transitions and system actions"
          />
          <CardBody>
            {timeline.length === 0 ? (
              <EmptyState title="No events recorded" description="No audit events found." />
            ) : (
              <ol className="space-y-2.5 border-l border-slate-200 pl-3.5">
                {timeline.map((ev) => (
                  <li key={ev.eventId} className="relative text-xs">
                    <div className="flex flex-wrap items-center justify-between gap-2">
                      <span className="font-mono font-semibold text-slate-900">
                        {ev.eventType}
                      </span>
                      <span className="inline-flex items-center gap-1 font-mono text-[11px] text-slate-500">
                        <Clock className="h-3 w-3" /> {formatUtcTimestamp(ev.eventTime)}
                      </span>
                    </div>
                    <p className="mt-0.5 text-slate-600">{ev.details}</p>
                    <p className="mt-0.5 font-mono text-[11px] text-slate-400">
                      actor={ev.actor}
                      {ev.previousStatus || ev.newStatus
                        ? ` · ${ev.previousStatus ?? '—'} → ${ev.newStatus ?? '—'}`
                        : ''}
                    </p>
                  </li>
                ))}
              </ol>
            )}
          </CardBody>
        </Card>
      </div>

      {/* Acknowledge Dialog */}
      <Modal
        open={ackModalOpen}
        title={`Acknowledge ${incident.incidentId}`}
        description="Record engineer acknowledgement and optional triage notes."
        onClose={() => setAckModalOpen(false)}
      >
        <form onSubmit={submitAcknowledge} className="space-y-3">
          {actionError ? (
            <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {actionError}
            </p>
          ) : null}
          <div>
            <label htmlFor="ack-note" className="block text-xs font-medium text-slate-700">
              Acknowledgement Note (optional)
            </label>
            <Textarea
              id="ack-note"
              value={ackNote}
              onChange={(e) => setAckNote(e.target.value)}
              placeholder="e.g., Investigating container logs and nginx upstream health."
              className="mt-1"
            />
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="secondary" size="sm" onClick={() => setAckModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" disabled={ackMutation.isPending}>
              {ackMutation.isPending ? 'Submitting…' : 'Confirm Acknowledge'}
            </Button>
          </div>
        </form>
      </Modal>

      {/* Resolve Dialog */}
      <Modal
        open={resolveModalOpen}
        title={`Resolve ${incident.incidentId}`}
        description="Document verified root cause and remediation steps performed."
        onClose={() => setResolveModalOpen(false)}
      >
        <form onSubmit={submitResolve} className="space-y-3">
          {actionError ? (
            <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
              {actionError}
            </p>
          ) : null}
          <div>
            <label htmlFor="resolve-summary" className="block text-xs font-medium text-slate-700">
              Resolution Summary (minimum 5 characters)
            </label>
            <Textarea
              id="resolve-summary"
              value={resolutionSummary}
              onChange={(e) => setResolutionSummary(e.target.value)}
              placeholder="e.g., Restarted nginx container and confirmed Blackbox HTTP 200 probe recovery."
              className="mt-1"
              required
            />
          </div>
          <div className="flex justify-end gap-2">
            <Button variant="secondary" size="sm" onClick={() => setResolveModalOpen(false)}>
              Cancel
            </Button>
            <Button type="submit" variant="primary" size="sm" disabled={resolveMutation.isPending}>
              {resolveMutation.isPending ? 'Resolving…' : 'Confirm Resolve'}
            </Button>
          </div>
        </form>
      </Modal>
    </div>
  );
}

function MetaRow({ label, value, mono = false }: { label: string; value: string; mono?: boolean }) {
  return (
    <div className="flex items-baseline justify-between gap-2 border-b border-slate-100 pb-1">
      <dt className="text-slate-500">{label}</dt>
      <dd className={`truncate text-right text-slate-900 ${mono ? 'font-mono text-[11px]' : ''}`}>
        {value}
      </dd>
    </div>
  );
}
