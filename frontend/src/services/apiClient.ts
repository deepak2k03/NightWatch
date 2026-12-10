import type { ApiErrorResponse } from '@/types/api';

const TOKEN_STORAGE_KEY = 'nightwatch.accessToken';
const USER_STORAGE_KEY = 'nightwatch.user';

export class ApiClientError extends Error {
  readonly status: number;
  readonly details: string[];
  readonly correlationId?: string;

  constructor(message: string, status: number, details: string[] = [], correlationId?: string) {
    super(message);
    this.name = 'ApiClientError';
    this.status = status;
    this.details = details;
    this.correlationId = correlationId;
  }
}

export function getApiBaseUrl(): string {
  const raw = import.meta.env.VITE_API_BASE_URL;
  if (typeof raw === 'string' && raw.trim().length > 0) {
    return raw.replace(/\/+$/, '');
  }
  return '/api/v1';
}

export function getStoredToken(): string | null {
  try {
    return localStorage.getItem(TOKEN_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function setStoredAuth(token: string, userJson: string): void {
  try {
    localStorage.setItem(TOKEN_STORAGE_KEY, token);
    localStorage.setItem(USER_STORAGE_KEY, userJson);
  } catch {
    // Storage unavailable in restricted browser context
  }
}

export function getStoredUserRaw(): string | null {
  try {
    return localStorage.getItem(USER_STORAGE_KEY);
  } catch {
    return null;
  }
}

export function clearStoredAuth(): void {
  try {
    localStorage.removeItem(TOKEN_STORAGE_KEY);
    localStorage.removeItem(USER_STORAGE_KEY);
  } catch {
    // Storage unavailable
  }
}

type UnauthorizedHandler = () => void;
let onUnauthorized: UnauthorizedHandler | null = null;

export function registerUnauthorizedHandler(handler: UnauthorizedHandler | null): void {
  onUnauthorized = handler;
}

function generateCorrelationId(): string {
  if (typeof crypto !== 'undefined' && typeof crypto.randomUUID === 'function') {
    return crypto.randomUUID();
  }
  return `nw-ui-${Date.now().toString(36)}-${Math.random().toString(36).slice(2, 8)}`;
}

export async function apiRequest<T>(path: string, init: RequestInit = {}): Promise<T> {
  const baseUrl = getApiBaseUrl();
  const normalizedPath = path.startsWith('/') ? path : `/${path}`;
  const url = `${baseUrl}${normalizedPath}`;

  const headers = new Headers(init.headers);
  if (!headers.has('Accept')) {
    headers.set('Accept', 'application/json');
  }
  if (init.body && !headers.has('Content-Type')) {
    headers.set('Content-Type', 'application/json');
  }
  headers.set('X-Correlation-ID', generateCorrelationId());

  const token = getStoredToken();
  if (token && !headers.has('Authorization')) {
    headers.set('Authorization', `Bearer ${token}`);
  }

  const response = await fetch(url, {
    ...init,
    headers,
  });

  if (response.status === 401 && !normalizedPath.startsWith('/auth/login')) {
    clearStoredAuth();
    onUnauthorized?.();
  }

  if (!response.ok) {
    let message = `Request failed with HTTP ${response.status}`;
    let details: string[] = [];
    let correlationId = response.headers.get('X-Correlation-ID') ?? undefined;
    try {
      const errorBody = (await response.json()) as Partial<ApiErrorResponse>;
      if (typeof errorBody.message === 'string' && errorBody.message.length > 0) {
        message = errorBody.message;
      }
      if (Array.isArray(errorBody.details)) {
        details = errorBody.details.filter((d): d is string => typeof d === 'string');
      }
      if (typeof errorBody.correlationId === 'string') {
        correlationId = errorBody.correlationId;
      }
    } catch {
      // Fallback to status message when body is non-JSON
    }
    throw new ApiClientError(message, response.status, details, correlationId);
  }

  if (response.status === 204) {
    return undefined as T;
  }

  return (await response.json()) as T;
}
