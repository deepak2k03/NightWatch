import type { ReactNode } from 'react';
import { AlertTriangle, Inbox, RefreshCw } from 'lucide-react';
import { Button } from '@/components/ui/Button';
import { ApiClientError } from '@/services/apiClient';

export function LoadingState({ rows = 5, label = 'Loading operational data…' }: { rows?: number; label?: string }) {
  return (
    <div className="space-y-2.5 p-4" role="status" aria-label={label}>
      <div className="h-4 w-44 animate-pulse rounded bg-slate-200" />
      <div className="space-y-2">
        {Array.from({ length: rows }).map((_, idx) => (
          <div key={idx} className="h-9 w-full animate-pulse rounded bg-slate-100" />
        ))}
      </div>
    </div>
  );
}

export function ErrorState({
  title = 'Unable to load data',
  error,
  onRetry,
}: {
  title?: string;
  error: unknown;
  onRetry?: () => void;
}) {
  const detail =
    error instanceof ApiClientError
      ? `HTTP ${error.status}: ${error.message}`
      : error instanceof Error
        ? error.message
        : 'Unexpected API failure';

  return (
    <div
      role="alert"
      className="flex flex-col items-start justify-between gap-3 rounded-md border border-red-200 bg-red-50/70 p-4 sm:flex-row sm:items-center"
    >
      <div className="flex items-start gap-2.5">
        <AlertTriangle className="mt-0.5 h-4 w-4 shrink-0 text-red-600" />
        <div>
          <p className="text-sm font-medium text-red-900">{title}</p>
          <p className="mt-0.5 text-xs text-red-700">{detail}</p>
        </div>
      </div>
      {onRetry ? (
        <Button variant="secondary" size="sm" onClick={onRetry}>
          <RefreshCw className="h-3.5 w-3.5" />
          Retry
        </Button>
      ) : null}
    </div>
  );
}

export function EmptyState({
  title,
  description,
  action,
}: {
  title: string;
  description: string;
  action?: ReactNode;
}) {
  return (
    <div className="flex flex-col items-center justify-center rounded-md border border-dashed border-slate-200 bg-slate-50/60 px-4 py-10 text-center">
      <Inbox className="h-6 w-6 text-slate-400" />
      <p className="mt-2 text-sm font-medium text-slate-800">{title}</p>
      <p className="mt-1 max-w-md text-xs text-slate-500">{description}</p>
      {action ? <div className="mt-3">{action}</div> : null}
    </div>
  );
}
