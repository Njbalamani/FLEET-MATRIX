import { createContext, useCallback, useContext, useEffect, useMemo, useState, type ReactNode } from 'react';
import {
  clearTokens,
  getAccessToken,
  getStoredRoles,
  getTenantName,
  persistAuthResponse,
  persistUser,
  readStoredUser,
  STORAGE_KEYS,
  api
} from '../api/client';
import type { AuthUser, UserResponse } from '../types';

interface AuthContextValue {
  user: AuthUser | null;
  ready: boolean;
  isAuthenticated: boolean;
  login: (email: string, password: string) => Promise<void>;
  logout: () => void;
  refreshProfile: () => Promise<void>;
  hasAnyRole: (roles: string[]) => boolean;
}

const AuthContext = createContext<AuthContextValue | null>(null);

function normalizeRole(role: string): string {
  return role.startsWith('ROLE_') ? role : `ROLE_${role}`;
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<AuthUser | null>(() => readStoredUser());
  const [ready, setReady] = useState(false);

  useEffect(() => {
    let active = true;

    async function bootstrap(): Promise<void> {
      if (!getAccessToken()) {
        if (active) {
          setUser(null);
          setReady(true);
        }
        return;
      }
      try {
        const profile = await api.auth.me();
        if (active) {
          persistUser(profile);
          setUser(readStoredUser());
        }
      } catch {
        if (!getAccessToken() && active) {
          setUser(null);
        }
      } finally {
        if (active) {
          setReady(true);
        }
      }
    }

    void bootstrap();
    return () => {
      active = false;
    };
  }, []);

  const login = useCallback(async (email: string, password: string): Promise<void> => {
    const session = await api.auth.login({ email, password });
    persistAuthResponse(session);

    let profile: UserResponse | null = null;
    try {
      profile = await api.auth.me();
    } catch {
      profile = null;
    }

    if (profile) {
      persistUser(profile, session.tenantName);
    } else {
      localStorage.setItem(
        STORAGE_KEYS.user,
        JSON.stringify({
          id: '',
          tenantId: session.tenantId,
          tenantName: session.tenantName,
          email,
          roles: session.roles ?? getStoredRoles(),
          active: true
        } satisfies AuthUser)
      );
    }
    setUser(readStoredUser());
  }, []);

  const logout = useCallback(() => {
    clearTokens();
    setUser(null);
  }, []);

  const refreshProfile = useCallback(async (): Promise<void> => {
    if (!getAccessToken()) {
      return;
    }
    const profile = await api.auth.me();
    persistUser(profile, getTenantName());
    setUser(readStoredUser());
  }, []);

  const hasAnyRole = useCallback(
    (roles: string[]): boolean => {
      if (roles.length === 0) {
        return true;
      }
      const expected = roles.map(normalizeRole);
      return (user?.roles ?? []).some((role) => expected.includes(normalizeRole(role)));
    },
    [user]
  );

  const value = useMemo<AuthContextValue>(
    () => ({
      user,
      ready,
      isAuthenticated: Boolean(user && getAccessToken()),
      login,
      logout,
      refreshProfile,
      hasAnyRole
    }),
    [user, ready, login, logout, refreshProfile, hasAnyRole]
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth(): AuthContextValue {
  const context = useContext(AuthContext);
  if (!context) {
    throw new Error('useAuth must be used within AuthProvider');
  }
  return context;
}
