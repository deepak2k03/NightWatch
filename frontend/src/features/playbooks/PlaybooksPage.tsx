import { useEffect, useState } from 'react';
import { BookOpen } from 'lucide-react';
import { usePlaybook, usePlaybooks } from '@/hooks/usePlaybooks';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { MarkdownBlock } from '@/components/shared/MarkdownBlock';
import { EmptyState, ErrorState, LoadingState } from '@/components/shared/StateViews';
import { cn } from '@/utils/cn';

export function PlaybooksPage() {
  const listQuery = usePlaybooks();
  const [selectedId, setSelectedId] = useState<string | null>(null);

  useEffect(() => {
    if (!selectedId && listQuery.data && listQuery.data.length > 0) {
      setSelectedId(listQuery.data[0]?.id ?? null);
    }
  }, [listQuery.data, selectedId]);

  const detailQuery = usePlaybook(selectedId);
  const playbooks = listQuery.data ?? [];

  return (
    <div className="space-y-4">
      <div>
        <h1 className="text-xl font-semibold tracking-tight text-slate-950">
          Remediation Playbooks
        </h1>
        <p className="text-xs text-slate-500">
          Version-controlled operational Markdown runbooks grounding NightWatch AI recommendations.
        </p>
      </div>

      {listQuery.isLoading ? (
        <LoadingState rows={6} />
      ) : listQuery.isError ? (
        <ErrorState
          title="Unable to load playbook registry"
          error={listQuery.error}
          onRetry={() => void listQuery.refetch()}
        />
      ) : playbooks.length === 0 ? (
        <EmptyState
          title="No playbooks found"
          description="Ensure playbooks/registry.json is mounted and valid."
        />
      ) : (
        <div className="grid gap-4 lg:grid-cols-3">
          <Card className="lg:col-span-1">
            <CardHeader
              title="Playbook Catalog"
              subtitle={`${playbooks.length} registered runbooks`}
            />
            <div className="divide-y divide-slate-100">
              {playbooks.map((pb) => {
                const active = pb.id === selectedId;
                return (
                  <button
                    key={pb.id}
                    type="button"
                    onClick={() => setSelectedId(pb.id)}
                    className={cn(
                      'w-full px-4 py-3 text-left transition-colors hover:bg-slate-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-inset focus-visible:ring-blue-600',
                      active ? 'bg-blue-50/70' : '',
                    )}
                  >
                    <div className="flex items-center justify-between gap-2">
                      <span className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-900">
                        <BookOpen className="h-3.5 w-3.5 text-blue-600" />
                        {pb.title}
                      </span>
                      <span className="font-mono text-[11px] text-slate-500">v{pb.version}</span>
                    </div>
                    <p className="mt-1 font-mono text-[11px] text-slate-500">
                      {pb.id} · {pb.category}
                    </p>
                    <div className="mt-1.5 flex flex-wrap gap-1">
                      {pb.supportedIncidentTypes.map((type) => (
                        <span
                          key={type}
                          className="rounded border border-slate-200 bg-white px-1.5 py-0.5 font-mono text-[10px] text-slate-700"
                        >
                          {type}
                        </span>
                      ))}
                    </div>
                  </button>
                );
              })}
            </div>
          </Card>

          <Card className="lg:col-span-2">
            <CardHeader
              title={detailQuery.data?.title ?? 'Select a playbook'}
              subtitle={
                detailQuery.data
                  ? `ID: ${detailQuery.data.id} · Version ${detailQuery.data.version} · Category: ${detailQuery.data.category}`
                  : undefined
              }
            />
            <CardBody>
              {detailQuery.isLoading ? (
                <LoadingState rows={8} />
              ) : detailQuery.isError ? (
                <ErrorState
                  title="Failed to load playbook Markdown"
                  error={detailQuery.error}
                  onRetry={() => void detailQuery.refetch()}
                />
              ) : detailQuery.data ? (
                <MarkdownBlock content={detailQuery.data.markdownContent} />
              ) : null}
            </CardBody>
          </Card>
        </div>
      )}
    </div>
  );
}
