import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { render, screen, waitFor } from '@testing-library/react';
import userEvent from '@testing-library/user-event';
import { MemoryRouter, Route, Routes } from 'react-router-dom';
import { beforeEach, describe, expect, it, vi } from 'vitest';
import { AuthProvider } from '@/hooks/AuthContext';
import { LoginPage } from '@/features/auth/LoginPage';
import { OverviewPage } from '@/features/dashboard/OverviewPage';
import { IncidentsPage } from '@/features/incidents/IncidentsPage';
import { IncidentDetailPage } from '@/features/incidents/IncidentDetailPage';
import { ProtectedRoute } from '@/components/shared/ProtectedRoute';

function renderWithProviders(ui: React.ReactNode, initialEntries: string[] = ['/']) {
  const client = new QueryClient({
    defaultOptions: {
      queries: { retry: false },
    },
  });
  return render(
    <QueryClientProvider client={client}>
      <AuthProvider>
        <MemoryRouter initialEntries={initialEntries}>{ui}</MemoryRouter>
      </AuthProvider>
    </QueryClientProvider>,
  );
}

function jsonResponse(body: unknown, status = 200): Response {
  return new Response(JSON.stringify(body), {
    status,
    headers: { 'Content-Type': 'application/json' },
  });
}

describe('NightWatch Frontend Application', () => {
  beforeEach(() => {
    localStorage.clear();
    vi.restoreAllMocks();
  });

  it('validates login credentials and shows error on 401', async () => {
    const fetchMock = vi.fn().mockResolvedValue(
      jsonResponse({ status: 401, message: 'Invalid credentials' }, 401),
    );
    vi.stubGlobal('fetch', fetchMock);

    renderWithProviders(
      <Routes>
        <Route path="/login" element={<LoginPage />} />
      </Routes>,
      ['/login'],
    );

    const user = userEvent.setup();
    await user.click(screen.getByRole('button', { name: /sign in/i }));
    expect(screen.getByRole('alert')).toHaveTextContent(/required/i);

    await user.type(screen.getByLabelText(/email address/i), 'admin@nightwatch.local');
    await user.type(screen.getByLabelText(/password/i), 'wrong-password');
    await user.click(screen.getByRole('button', { name: /sign in/i }));

    await waitFor(() => {
      expect(screen.getByRole('alert')).toHaveTextContent(/invalid email or password/i);
    });
  });

  it('renders OverviewPage KPIs and supports error retry state', async () => {
    localStorage.setItem('nightwatch.accessToken', 'test-jwt');
    localStorage.setItem(
      'nightwatch.user',
      JSON.stringify({
        userId: 'USR-1',
        email: 'admin@nightwatch.local',
        fullName: 'NightWatch Admin',
        role: 'ADMIN',
        telegramChatId: null,
        active: true,
        createdAt: '2026-12-10T00:00:00Z',
      }),
    );

    let summaryCalls = 0;
    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      if (url.endsWith('/auth/me')) {
        return jsonResponse({
          userId: 'USR-1',
          email: 'admin@nightwatch.local',
          fullName: 'NightWatch Admin',
          role: 'ADMIN',
          telegramChatId: null,
          active: true,
          createdAt: '2026-12-10T00:00:00Z',
        });
      }
      if (url.endsWith('/incidents/summary')) {
        summaryCalls += 1;
        if (summaryCalls === 1) {
          return jsonResponse({ status: 503, message: 'Backend warming up' }, 503);
        }
        return jsonResponse({
          totalOpen: 2,
          criticalOpen: 1,
          analyzing: 0,
          awaitingEngineer: 1,
          escalated: 0,
          resolvedToday: 3,
          autoClosedToday: 1,
          byStatus: { AWAITING_ENGINEER: 1, ACKNOWLEDGED: 1, RESOLVED: 3, AUTO_CLOSED: 1 },
        });
      }
      if (url.includes('/incidents?')) {
        return jsonResponse({ items: [], page: 0, size: 10, totalElements: 0, totalPages: 0 });
      }
      if (url.endsWith('/resources')) {
        return jsonResponse([
          {
            resourceId: 'demo-nginx',
            name: 'Demo Nginx',
            resourceType: 'SERVICE',
            environment: 'dev',
            hostAddress: 'http://demo-nginx:8088',
            healthStatus: 'UP',
            metadata: {},
            createdAt: '2026-12-10T00:00:00Z',
            updatedAt: '2026-12-10T00:00:00Z',
            owners: [],
          },
        ]);
      }
      if (url.endsWith('/playbooks')) {
        return jsonResponse([]);
      }
      return jsonResponse({});
    });
    vi.stubGlobal('fetch', fetchMock);

    renderWithProviders(
      <Routes>
        <Route path="/" element={<OverviewPage />} />
      </Routes>,
    );

    await waitFor(() => {
      expect(screen.getByText(/failed to load incident summary kpis/i)).toBeInTheDocument();
    });

    const user = userEvent.setup();
    await user.click(screen.getByRole('button', { name: /retry/i }));

    await waitFor(() => {
      expect(screen.getByText('Active Incidents')).toBeInTheDocument();
      expect(screen.getByText('Demo Nginx')).toBeInTheDocument();
    });
  });

  it('renders IncidentsPage filters and IncidentDetailPage recommendations & acknowledge action', async () => {
    localStorage.setItem('nightwatch.accessToken', 'test-jwt');
    localStorage.setItem(
      'nightwatch.user',
      JSON.stringify({
        userId: 'USR-ENG',
        email: 'sre@nightwatch.local',
        fullName: 'OnCall SRE',
        role: 'ENGINEER',
        telegramChatId: null,
        active: true,
        createdAt: '2026-12-10T00:00:00Z',
      }),
    );

    let acked = false;
    const fetchMock = vi.fn(async (input: RequestInfo | URL) => {
      const url = String(input);
      if (url.endsWith('/auth/me') || url.endsWith('/users')) {
        const eng = {
          userId: 'USR-ENG',
          email: 'sre@nightwatch.local',
          fullName: 'OnCall SRE',
          role: 'ENGINEER',
          telegramChatId: null,
          active: true,
          createdAt: '2026-12-10T00:00:00Z',
        };
        return jsonResponse(url.endsWith('/users') ? [eng] : eng);
      }
      if (url.includes('/incidents?')) {
        return jsonResponse({
          items: [
            {
              incidentId: 'INC-20261210-ABCD1234',
              resourceId: 'demo-nginx',
              incidentType: 'SERVICE_DOWN',
              severity: 'CRITICAL',
              status: 'AWAITING_ENGINEER',
              assignedEngineerId: 'USR-ENG',
              title: 'Demo Nginx down',
              detectedAt: '2026-12-10T12:00:00Z',
            },
          ],
          page: 0,
          size: 20,
          totalElements: 1,
          totalPages: 1,
        });
      }
      if (url.endsWith('/incidents/INC-20261210-ABCD1234/acknowledge')) {
        acked = true;
        return jsonResponse({ status: 'ACKNOWLEDGED' });
      }
      if (url.endsWith('/incidents/INC-20261210-ABCD1234')) {
        return jsonResponse({
          incident: {
            incidentId: 'INC-20261210-ABCD1234',
            fingerprint: 'fp-1',
            incidentType: 'SERVICE_DOWN',
            resourceId: 'demo-nginx',
            severity: 'CRITICAL',
            status: acked ? 'ACKNOWLEDGED' : 'AWAITING_ENGINEER',
            title: 'Demo Nginx down',
            summary: 'HTTP health probe failed on demo-nginx',
            observedValue: 0,
            threshold: 1,
            unit: 'up',
            playbookId: 'service_down',
            assignedEngineerId: 'USR-ENG',
            labels: { alertname: 'ServiceUnavailable' },
            annotations: {},
            correlationId: 'corr-123',
            detectedAt: '2026-12-10T12:00:00Z',
            lastSeenAt: '2026-12-10T12:00:00Z',
            acknowledgedAt: acked ? '2026-12-10T12:02:00Z' : null,
            resolvedAt: null,
            recoveredAt: null,
            resolutionSummary: null,
            updatedAt: '2026-12-10T12:00:00Z',
            version: 2,
          },
          recommendations: [
            {
              analysisId: 'ANALYSIS-1',
              createdAt: '2026-12-10T12:00:10Z',
              status: 'ANALYSIS_COMPLETED',
              summary: 'ServiceUnavailable probe failed on demo-nginx.',
              observedFacts: ['HTTP probe returned 0'],
              possibleCauses: ['Nginx process stopped'],
              recommendationsJson: JSON.stringify([
                {
                  step: 1,
                  action: 'Inspect container logs and restart demo-nginx',
                  risk: 'LOW',
                  reason: 'Confirm upstream socket status.',
                },
              ]),
              playbookId: 'service_down',
              playbookVersion: '1.0.0',
              requiresHumanIntervention: true,
              modelUsed: 'qwen3:4b',
              errorReason: null,
            },
          ],
          timeline: [],
          notifications: [
            {
              incidentId: 'INC-20261210-ABCD1234',
              createdAt: '2026-12-10T12:00:12Z',
              notificationId: 'notif-1',
              channel: 'log',
              recipient: 'sre@nightwatch.local',
              deliveryStatus: 'LOGGED_DEV_ONLY',
              dedupKey: 'dedup-1',
              attemptCount: 1,
              providerMessageId: 'log-123',
              errorMessage: null,
            },
          ],
        });
      }
      if (url.endsWith('/playbooks/service_down')) {
        return jsonResponse({
          id: 'service_down',
          version: '1.0.0',
          title: 'Service Unavailable Remediation',
          category: 'application',
          supportedIncidentTypes: ['SERVICE_DOWN'],
          markdownContent: '# Service Unavailable\n- Inspect service logs',
        });
      }
      return jsonResponse({});
    });
    vi.stubGlobal('fetch', fetchMock);

    renderWithProviders(
      <Routes>
        <Route path="/incidents" element={<IncidentsPage />} />
        <Route path="/incidents/:incidentId" element={<IncidentDetailPage />} />
      </Routes>,
      ['/incidents'],
    );

    await waitFor(() => {
      expect(screen.getByText('INC-20261210-ABCD1234')).toBeInTheDocument();
    });

    const user = userEvent.setup();
    await user.click(screen.getByText('INC-20261210-ABCD1234'));

    await waitFor(() => {
      expect(screen.getByText(/Inspect container logs and restart demo-nginx/i)).toBeInTheDocument();
      expect(screen.getByText('LOGGED (DEV ONLY)')).toBeInTheDocument();
    });

    await user.click(screen.getByRole('button', { name: /^acknowledge$/i }));
    await user.type(screen.getByLabelText(/acknowledgement note/i), 'On it now');
    await user.click(screen.getByRole('button', { name: /confirm acknowledge/i }));

    await waitFor(() => {
      expect(acked).toBe(true);
    });
  });

  it('blocks VIEWER from ADMIN-only routes in ProtectedRoute', async () => {
    localStorage.setItem('nightwatch.accessToken', 'viewer-jwt');
    localStorage.setItem(
      'nightwatch.user',
      JSON.stringify({
        userId: 'USR-VIEW',
        email: 'viewer@nightwatch.local',
        fullName: 'ReadOnly Viewer',
        role: 'VIEWER',
        telegramChatId: null,
        active: true,
        createdAt: '2026-12-10T00:00:00Z',
      }),
    );

    vi.stubGlobal(
      'fetch',
      vi.fn().mockResolvedValue(
        jsonResponse({
          userId: 'USR-VIEW',
          email: 'viewer@nightwatch.local',
          fullName: 'ReadOnly Viewer',
          role: 'VIEWER',
          telegramChatId: null,
          active: true,
          createdAt: '2026-12-10T00:00:00Z',
        }),
      ),
    );

    renderWithProviders(
      <Routes>
        <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
          <Route path="/settings" element={<div>Admin Settings</div>} />
        </Route>
      </Routes>,
      ['/settings'],
    );

    await waitFor(() => {
      expect(screen.getByText(/insufficient permissions/i)).toBeInTheDocument();
    });
    expect(screen.queryByText('Admin Settings')).not.toBeInTheDocument();
  });
});
