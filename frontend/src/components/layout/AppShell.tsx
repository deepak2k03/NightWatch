import { useState } from 'react';
import { NavLink, Outlet, useNavigate } from 'react-router-dom';
import {
  Activity,
  AlertOctagon,
  BookOpen,
  ExternalLink,
  FileClock,
  LayoutDashboard,
  LogOut,
  Menu,
  Server,
  Settings,
  ShieldCheck,
  Users,
  X,
} from 'lucide-react';
import { useAuth } from '@/hooks/AuthContext';
import { RoleBadge } from '@/components/shared/Badges';
import { cn } from '@/utils/cn';
import { getGrafanaUrl, getPollIntervalMs } from '@/utils/format';
import type { Role } from '@/types/api';

interface NavItem {
  to: string;
  label: string;
  icon: typeof LayoutDashboard;
  roles?: Role[];
}

const PRIMARY_NAV: NavItem[] = [
  { to: '/', label: 'Overview', icon: LayoutDashboard },
  { to: '/incidents', label: 'Incidents', icon: AlertOctagon },
  { to: '/resources', label: 'Resources', icon: Server },
  { to: '/playbooks', label: 'Playbooks', icon: BookOpen },
];

const ADMIN_NAV: NavItem[] = [
  { to: '/team', label: 'Team & On-Call', icon: Users, roles: ['ADMIN', 'ENGINEER'] },
  { to: '/audit-logs', label: 'Audit Logs', icon: FileClock, roles: ['ADMIN'] },
  { to: '/settings', label: 'Settings', icon: Settings, roles: ['ADMIN'] },
];

export function AppShell() {
  const { user, logout, hasRole } = useAuth();
  const navigate = useNavigate();
  const [mobileNavOpen, setMobileNavOpen] = useState(false);

  const pollSeconds = Math.round(getPollIntervalMs() / 1000);
  const grafanaUrl = getGrafanaUrl();

  const handleLogout = () => {
    logout();
    navigate('/login', { replace: true });
  };

  const renderLinks = (items: NavItem[]) =>
    items
      .filter((item) => !item.roles || hasRole(...item.roles))
      .map((item) => {
        const Icon = item.icon;
        return (
          <NavLink
            key={item.to}
            to={item.to}
            end={item.to === '/'}
            onClick={() => setMobileNavOpen(false)}
            className={({ isActive }) =>
              cn(
                'flex items-center gap-2.5 rounded-md px-2.5 py-1.5 text-[13px] font-medium transition-colors focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-500',
                isActive
                  ? 'bg-slate-800 text-white'
                  : 'text-slate-300 hover:bg-slate-900 hover:text-white',
              )
            }
          >
            <Icon className="h-4 w-4 shrink-0 text-slate-400" />
            <span>{item.label}</span>
          </NavLink>
        );
      });

  const sidebarContent = (
    <div className="flex h-full flex-col bg-slate-950 text-slate-100">
      <div className="flex h-13 items-center justify-between border-b border-slate-800 px-3.5 py-3">
        <div className="flex items-center gap-2">
          <ShieldCheck className="h-5 w-5 text-blue-500" />
          <div>
            <p className="text-sm font-semibold tracking-tight text-white">NightWatch</p>
            <p className="text-[10px] uppercase tracking-wider text-slate-400">Incident Ops</p>
          </div>
        </div>
        <button
          type="button"
          onClick={() => setMobileNavOpen(false)}
          aria-label="Close navigation menu"
          className="rounded p-1 text-slate-400 hover:bg-slate-800 hover:text-white lg:hidden"
        >
          <X className="h-4 w-4" />
        </button>
      </div>

      <nav className="flex-1 space-y-5 overflow-y-auto px-2.5 py-4" aria-label="Primary navigation">
        <div className="space-y-1">
          <p className="px-2.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
            Operations
          </p>
          {renderLinks(PRIMARY_NAV)}
        </div>

        {ADMIN_NAV.some((item) => !item.roles || hasRole(...item.roles)) ? (
          <div className="space-y-1">
            <p className="px-2.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
              Administration
            </p>
            {renderLinks(ADMIN_NAV)}
          </div>
        ) : null}

        <div className="space-y-1">
          <p className="px-2.5 text-[10px] font-semibold uppercase tracking-wider text-slate-500">
            Telemetry
          </p>
          <a
            href={grafanaUrl}
            target="_blank"
            rel="noreferrer"
            className="flex items-center justify-between rounded-md px-2.5 py-1.5 text-[13px] font-medium text-slate-300 transition-colors hover:bg-slate-900 hover:text-white"
          >
            <span className="flex items-center gap-2.5">
              <Activity className="h-4 w-4 text-slate-400" />
              Grafana Metrics
            </span>
            <ExternalLink className="h-3.5 w-3.5 text-slate-500" />
          </a>
        </div>
      </nav>

      <div className="border-t border-slate-800 p-3 text-[11px] text-slate-400">
        <div className="flex items-center gap-2">
          <span className="h-2 w-2 rounded-full bg-emerald-500" aria-hidden="true" />
          <span>Auto-polling every {pollSeconds}s</span>
        </div>
      </div>
    </div>
  );

  return (
    <div className="flex min-h-screen bg-slate-50 text-slate-900">
      {/* Desktop rail */}
      <aside className="hidden w-56 shrink-0 border-r border-slate-800 lg:block">
        <div className="sticky top-0 h-screen">{sidebarContent}</div>
      </aside>

      {/* Mobile drawer */}
      {mobileNavOpen ? (
        <div className="fixed inset-0 z-40 flex lg:hidden">
          <div
            className="fixed inset-0 bg-slate-950/60"
            onClick={() => setMobileNavOpen(false)}
            aria-hidden="true"
          />
          <aside className="relative z-50 w-60 max-w-full">{sidebarContent}</aside>
        </div>
      ) : null}

      <div className="flex min-w-0 flex-1 flex-col">
        <header className="sticky top-0 z-20 flex h-13 items-center justify-between border-b border-slate-200 bg-white px-4 py-2.5">
          <div className="flex items-center gap-2.5">
            <button
              type="button"
              onClick={() => setMobileNavOpen(true)}
              aria-label="Open navigation menu"
              className="rounded p-1.5 text-slate-600 hover:bg-slate-100 lg:hidden"
            >
              <Menu className="h-4 w-4" />
            </button>
            <span className="text-xs font-medium text-slate-500">
              Enterprise Infrastructure Incident &amp; AI Remediation Console
            </span>
          </div>

          {user ? (
            <div className="flex items-center gap-3">
              <div className="hidden text-right sm:block">
                <p className="text-xs font-medium text-slate-900">{user.fullName}</p>
                <p className="font-mono text-[11px] text-slate-500">{user.email}</p>
              </div>
              <RoleBadge role={user.role} />
              <button
                type="button"
                onClick={handleLogout}
                title="Sign out"
                className="inline-flex items-center gap-1 rounded border border-slate-200 bg-white px-2 py-1 text-xs font-medium text-slate-700 hover:bg-slate-50 focus-visible:outline-none focus-visible:ring-2 focus-visible:ring-blue-600"
              >
                <LogOut className="h-3.5 w-3.5" />
                <span className="hidden sm:inline">Sign out</span>
              </button>
            </div>
          ) : null}
        </header>

        <main className="flex-1 p-4 sm:p-6">
          <div className="mx-auto max-w-[1440px]">
            <Outlet />
          </div>
        </main>
      </div>
    </div>
  );
}
