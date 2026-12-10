import { QueryClient, QueryClientProvider } from '@tanstack/react-query';
import { BrowserRouter, Navigate, Route, Routes } from 'react-router-dom';
import { AuthProvider } from '@/hooks/AuthContext';
import { AppShell } from '@/components/layout/AppShell';
import { ProtectedRoute } from '@/components/shared/ProtectedRoute';
import { LoginPage } from '@/features/auth/LoginPage';
import { OverviewPage } from '@/features/dashboard/OverviewPage';
import { IncidentsPage } from '@/features/incidents/IncidentsPage';
import { IncidentDetailPage } from '@/features/incidents/IncidentDetailPage';
import { ResourcesPage } from '@/features/resources/ResourcesPage';
import { PlaybooksPage } from '@/features/playbooks/PlaybooksPage';
import { TeamPage } from '@/features/team/TeamPage';
import { AuditLogsPage } from '@/features/audit/AuditLogsPage';
import { SettingsPage } from '@/features/settings/SettingsPage';

const queryClient = new QueryClient({
  defaultOptions: {
    queries: {
      retry: 1,
      staleTime: 2000,
      refetchOnWindowFocus: false,
    },
  },
});

export function NightWatchRoutes() {
  return (
    <Routes>
      <Route path="/login" element={<LoginPage />} />

      <Route element={<ProtectedRoute />}>
        <Route element={<AppShell />}>
          <Route index element={<OverviewPage />} />
          <Route path="incidents" element={<IncidentsPage />} />
          <Route path="incidents/:incidentId" element={<IncidentDetailPage />} />
          <Route path="resources" element={<ResourcesPage />} />
          <Route path="playbooks" element={<PlaybooksPage />} />

          <Route element={<ProtectedRoute allowedRoles={['ADMIN', 'ENGINEER']} />}>
            <Route path="team" element={<TeamPage />} />
          </Route>

          <Route element={<ProtectedRoute allowedRoles={['ADMIN']} />}>
            <Route path="audit-logs" element={<AuditLogsPage />} />
            <Route path="settings" element={<SettingsPage />} />
          </Route>
        </Route>
      </Route>

      <Route path="*" element={<Navigate to="/" replace />} />
    </Routes>
  );
}

export function App() {
  return (
    <QueryClientProvider client={queryClient}>
      <AuthProvider>
        <BrowserRouter>
          <NightWatchRoutes />
        </BrowserRouter>
      </AuthProvider>
    </QueryClientProvider>
  );
}
