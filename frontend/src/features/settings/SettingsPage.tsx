import { useEffect, useState, type FormEvent } from 'react';
import { Bell, ExternalLink, RefreshCw, Save } from 'lucide-react';
import { useNotificationSettings, useUpdateNotificationSettings } from '@/hooks/useOperations';
import { Button } from '@/components/ui/Button';
import { Card, CardBody, CardHeader } from '@/components/ui/Card';
import { ErrorState, LoadingState } from '@/components/shared/StateViews';
import { ApiClientError } from '@/services/apiClient';
import { getGrafanaUrl, getPollIntervalMs } from '@/utils/format';

export function SettingsPage() {
  const settingsQuery = useNotificationSettings(true);
  const updateMutation = useUpdateNotificationSettings();

  const [selectedChannels, setSelectedChannels] = useState<string[]>([]);
  const [saveNotice, setSaveNotice] = useState<string | null>(null);
  const [saveError, setSaveError] = useState<string | null>(null);

  useEffect(() => {
    if (settingsQuery.data) {
      setSelectedChannels(
        settingsQuery.data.filter((c) => c.enabled).map((c) => c.channel),
      );
    }
  }, [settingsQuery.data]);

  const toggleChannel = (channel: string) => {
    setSaveNotice(null);
    setSaveError(null);
    setSelectedChannels((prev) =>
      prev.includes(channel) ? prev.filter((c) => c !== channel) : [...prev, channel],
    );
  };

  const handleSave = async (e: FormEvent) => {
    e.preventDefault();
    setSaveNotice(null);
    setSaveError(null);
    if (selectedChannels.length === 0) {
      setSaveError('At least one notification channel must remain active.');
      return;
    }
    try {
      await updateMutation.mutateAsync(selectedChannels);
      setSaveNotice('Active notification channels updated in backend memory (until restart).');
    } catch (err) {
      setSaveError(err instanceof ApiClientError ? err.message : 'Failed to update settings');
    }
  };

  return (
    <div className="space-y-4">
      <div className="flex flex-wrap items-center justify-between gap-3">
        <div>
          <h1 className="text-xl font-semibold tracking-tight text-slate-950">Settings</h1>
          <p className="text-xs text-slate-500">
            Configure active notification providers and inspect runtime telemetry endpoints.
          </p>
        </div>
        <Button variant="secondary" size="sm" onClick={() => void settingsQuery.refetch()}>
          <RefreshCw className="h-3.5 w-3.5" />
          Refresh
        </Button>
      </div>

      <div className="grid gap-4 lg:grid-cols-2">
        <Card>
          <CardHeader
            title="Notification Providers"
            subtitle="External credentials remain server-side via environment variables (.env)"
          />
          <CardBody>
            {settingsQuery.isLoading ? (
              <LoadingState rows={3} />
            ) : settingsQuery.isError ? (
              <ErrorState
                title="Unable to load notification settings"
                error={settingsQuery.error}
                onRetry={() => void settingsQuery.refetch()}
              />
            ) : (
              <form onSubmit={handleSave} className="space-y-3">
                {saveError ? (
                  <p className="rounded border border-red-200 bg-red-50 px-3 py-2 text-xs text-red-700">
                    {saveError}
                  </p>
                ) : null}
                {saveNotice ? (
                  <p className="rounded border border-emerald-200 bg-emerald-50 px-3 py-2 text-xs text-emerald-800">
                    {saveNotice}
                  </p>
                ) : null}

                <div className="space-y-2">
                  {(settingsQuery.data ?? []).map((prov) => {
                    const checked = selectedChannels.includes(prov.channel);
                    return (
                      <label
                        key={prov.channel}
                        className="flex cursor-pointer items-center justify-between rounded border border-slate-200 px-3 py-2.5 hover:bg-slate-50"
                      >
                        <div className="flex items-center gap-2.5">
                          <input
                            type="checkbox"
                            checked={checked}
                            onChange={() => toggleChannel(prov.channel)}
                            className="h-4 w-4 rounded border-slate-300 text-blue-600 focus:ring-blue-600"
                          />
                          <div>
                            <p className="inline-flex items-center gap-1.5 text-xs font-semibold text-slate-900">
                              <Bell className="h-3.5 w-3.5 text-slate-400" />
                              {prov.channel.toUpperCase()}
                              {prov.channel === 'log' ? ' (Dev Console Only)' : ''}
                            </p>
                            <p className="text-[11px] text-slate-500">
                              {prov.configured
                                ? 'Provider configuration detected on server'
                                : 'Missing external credentials/host in server environment'}
                            </p>
                          </div>
                        </div>
                        <span
                          className={`rounded border px-1.5 py-0.5 text-[11px] font-medium ${
                            prov.configured
                              ? 'border-emerald-200 bg-emerald-50 text-emerald-700'
                              : 'border-slate-200 bg-slate-100 text-slate-600'
                          }`}
                        >
                          {prov.configured ? 'CONFIGURED' : 'UNCONFIGURED'}
                        </span>
                      </label>
                    );
                  })}
                </div>

                <div className="flex justify-end pt-2">
                  <Button type="submit" variant="primary" size="sm" disabled={updateMutation.isPending}>
                    <Save className="h-3.5 w-3.5" />
                    {updateMutation.isPending ? 'Saving…' : 'Save Active Channels'}
                  </Button>
                </div>
              </form>
            )}
          </CardBody>
        </Card>

        <Card>
          <CardHeader title="Runtime Configuration & Observability" />
          <CardBody className="space-y-3 text-xs">
            <div className="flex items-center justify-between border-b border-slate-100 pb-2">
              <span className="text-slate-500">UI Polling Interval</span>
              <span className="font-mono text-slate-900">{getPollIntervalMs()} ms</span>
            </div>
            <div className="flex items-center justify-between border-b border-slate-100 pb-2">
              <span className="text-slate-500">API Base Path</span>
              <span className="font-mono text-slate-900">
                {import.meta.env.VITE_API_BASE_URL || '/api/v1'}
              </span>
            </div>
            <div className="flex items-center justify-between">
              <span className="text-slate-500">Grafana Infrastructure Metrics</span>
              <a
                href={getGrafanaUrl()}
                target="_blank"
                rel="noreferrer"
                className="inline-flex items-center gap-1 font-medium text-blue-700 hover:underline"
              >
                Open Grafana <ExternalLink className="h-3 w-3" />
              </a>
            </div>
          </CardBody>
        </Card>
      </div>
    </div>
  );
}
