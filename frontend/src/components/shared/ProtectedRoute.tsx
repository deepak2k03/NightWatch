import { Navigate, Outlet, useLocation } from 'react-router-dom';
import { ShieldAlert } from 'lucide-react';
import { useAuth } from '@/hooks/AuthContext';
import type { Role } from '@/types/api';
import { LoadingState } from './StateViews';

export function ProtectedRoute({ allowedRoles }: { allowedRoles?: Role[] }) {
  const { isAuthenticated, isInitializing, user } = useAuth();
  const location = useLocation();

  if (isInitializing) {
    return (
      <div className="mx-auto max-w-4xl py-12">
        <LoadingState label="Restoring operator session…" rows={4} />
      </div>
    );
  }

  if (!isAuthenticated || !user) {
    return <Navigate to="/login" replace state={{ from: location.pathname }} />;
  }

  if (allowedRoles && !allowedRoles.includes(user.role)) {
    return (
      <div className="rounded-md border border-amber-200 bg-amber-50 p-6">
        <div className="flex items-start gap-3">
          <ShieldAlert className="mt-0.5 h-5 w-5 text-amber-700" />
          <div>
            <h2 className="text-sm font-semibold text-amber-950">Insufficient permissions</h2>
            <p className="mt-1 text-xs text-amber-800">
              Your current role (<span className="font-mono font-medium">{user.role}</span>) is not authorized for
              this administration view. Contact a NightWatch administrator if access is required.
            </p>
          </div>
        </div>
      </div>
    );
  }

  return <Outlet />;
}
