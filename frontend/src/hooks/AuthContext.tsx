import {
  createContext,
  useCallback,
  useContext,
  useEffect,
  useMemo,
  useState,
  type ReactNode,
} from 'react';
import { authApi } from '@/services/authApi';
import {
  clearStoredAuth,
  getStoredToken,
  getStoredUserRaw,
  registerUnauthorizedHandler,
  setStoredAuth,
} from '@/services/apiClient';
import type { Role, UserSummary } from '@/types/api';

interface AuthContextValue {
  user: UserSummary | null;
  token: string | null;
  isAuthenticated: boolean;
  isInitializing: boolean;
  login: (email: string, password: string) => Promise<UserSummary>;
  logout: () => void;
  hasRole: (...roles: Role[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function parseStoredUser(): UserSummary | null {
  const raw = getStoredUserRaw();
  if (!raw) return null;
  try {
    return JSON.parse(raw) as UserSummary;
  } catch {
    return null;
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [token, setToken] = useState<string | null>(() => getStoredToken());
  const [user, setUser] = useState<UserSummary | null>(() => parseStoredUser());
  const [isInitializing, setIsInitializing] = useState<boolean>(() => Boolean(getStoredToken()));

  const logout = useCallback(() => {
    clearStoredAuth();
    setToken(null);
    setUser(null);
  }, []);

  useEffect(() => {
    registerUnauthorizedHandler(() => {
      setToken(null);
      setUser(null);
    });
    return () => registerUnauthorizedHandler(null);
  }, []);

  useEffect(() => {
    let active = true;
    const currentToken = getStoredToken();
    if (!currentToken) {
      setIsInitializing(false);
      return;
    }

    authApi
      .me()
      .then((me) => {
        if (!active) return;
        setUser(me);
        setStoredAuth(currentToken, JSON.stringify(me));
      })
      .catch(() => {
        if (!active) return;
        clearStoredAuth();
        setToken(null);
        setUser(null);
      })
      .finally(() => {
        if (active) setIsInitializing(false);
      });

    return () => {
      active = false;
    };
  }, []);

  const login = useCallback(async (email: string, password: string): Promise<UserSummary> => {
    const resp = await authApi.login({ email, password });
    setStoredAuth(resp.accessToken, JSON.stringify(resp.user));
    setToken(resp.accessToken);
    setUser(resp.user);
    return resp.user;
  }, []);

  const hasRole = useCallback(
    (...roles: Role[]): boolean => {
      if (!user) return false;
      return roles.includes(user.role);
    },
    [user],
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      token,
      isAuthenticated: Boolean(token && user),
      isInitializing,
      login,
      logout,
      hasRole,
    }),
    [user, token, isInitializing, login, logout, hasRole],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error('useAuth must be used inside AuthProvider');
  }
  return ctx;
}
