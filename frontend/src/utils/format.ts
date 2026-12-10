import type { ParsedRecommendationStep } from '@/types/api';

export function formatUtcTimestamp(iso: string | null | undefined): string {
  if (!iso) {
    return '—';
  }
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  return date.toISOString().replace('T', ' ').slice(0, 19) + ' UTC';
}

export function formatRelativeTime(iso: string | null | undefined): string {
  if (!iso) {
    return '—';
  }
  const date = new Date(iso);
  if (Number.isNaN(date.getTime())) {
    return iso;
  }
  const diffSec = Math.floor((Date.now() - date.getTime()) / 1000);
  if (diffSec < 0) {
    return 'just now';
  }
  if (diffSec < 60) {
    return `${diffSec}s ago`;
  }
  const diffMin = Math.floor(diffSec / 60);
  if (diffMin < 60) {
    return `${diffMin}m ago`;
  }
  const diffHr = Math.floor(diffMin / 60);
  if (diffHr < 24) {
    return `${diffHr}h ago`;
  }
  const diffDay = Math.floor(diffHr / 24);
  return `${diffDay}d ago`;
}

export function parseRecommendationSteps(rawJson: string | null | undefined): ParsedRecommendationStep[] {
  if (!rawJson) {
    return [];
  }
  try {
    const parsed: unknown = JSON.parse(rawJson);
    if (!Array.isArray(parsed)) {
      return [];
    }
    return parsed
      .filter((item): item is Record<string, unknown> => typeof item === 'object' && item !== null)
      .map((item, idx) => ({
        step: typeof item.step === 'number' ? item.step : idx + 1,
        action: typeof item.action === 'string' ? item.action : String(item.action ?? ''),
        risk: typeof item.risk === 'string' ? item.risk : 'MEDIUM',
        reason: typeof item.reason === 'string' ? item.reason : '',
      }));
  } catch {
    return [];
  }
}

export function getPollIntervalMs(): number {
  const raw = import.meta.env.VITE_POLL_INTERVAL_MS;
  const parsed = raw ? Number(raw) : 5000;
  return Number.isFinite(parsed) && parsed >= 1000 ? parsed : 5000;
}

export function getGrafanaUrl(): string {
  const url = import.meta.env.VITE_GRAFANA_URL;
  return typeof url === 'string' && url.trim().length > 0 ? url : 'http://localhost:3000';
}
