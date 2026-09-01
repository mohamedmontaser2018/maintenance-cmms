"use client";

import { createContext, useCallback, useEffect, useState, ReactNode } from "react";
import { useRouter } from "next/navigation";
import { getAccessToken, setAccessToken, setRefreshToken } from "@/services/apiClient";
import { login as loginRequest } from "@/services/authService";

interface AuthState {
  username: string | null;
  userId: number | null;
  permissions: string[];
  isAuthenticated: boolean;
  loading: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => void;
  hasPermission: (code: string) => boolean;
  hasAnyPermission: (codes: string[]) => boolean;
}

const SESSION_KEY = "cmms_session";

export const AuthContext = createContext<AuthState | undefined>(undefined);

export function AuthProvider({ children }: { children: ReactNode }) {
  const [username, setUsername] = useState<string | null>(null);
  const [userId, setUserId] = useState<number | null>(null);
  const [permissions, setPermissions] = useState<string[]>([]);
  const [loading, setLoading] = useState(true);
  const router = useRouter();

  useEffect(() => {
    // Deliberate one-time sync from localStorage (a client-only external
    // source) after mount, so server and first-client-render markup match
    // and React doesn't hit a hydration mismatch. This is the standard
    // "read client-only storage after mount" pattern, not a derived-state
    // anti-pattern - eslint-disable is intentional here.
    /* eslint-disable react-hooks/set-state-in-effect */
    const token = getAccessToken();
    const raw = typeof window !== "undefined" ? window.localStorage.getItem(SESSION_KEY) : null;
    if (token && raw) {
      const session = JSON.parse(raw) as { username: string; userId: number; permissions: string[] };
      setUsername(session.username);
      setUserId(session.userId);
      setPermissions(session.permissions);
    }
    setLoading(false);
    /* eslint-enable react-hooks/set-state-in-effect */
  }, []);

  const login = useCallback(async (u: string, password: string) => {
    const response = await loginRequest(u, password);
    setAccessToken(response.accessToken);
    setRefreshToken(response.refreshToken);
    window.localStorage.setItem(
      SESSION_KEY,
      JSON.stringify({
        username: response.username,
        userId: response.userId,
        permissions: response.permissions,
      })
    );
    setUsername(response.username);
    setUserId(response.userId);
    setPermissions(response.permissions);
  }, []);

  const logout = useCallback(() => {
    setAccessToken(null);
    setRefreshToken(null);
    window.localStorage.removeItem(SESSION_KEY);
    setUsername(null);
    setUserId(null);
    setPermissions([]);
    router.push("/login");
  }, [router]);

  const hasPermission = useCallback((code: string) => permissions.includes(code), [permissions]);
  const hasAnyPermission = useCallback(
    (codes: string[]) => codes.some((c) => permissions.includes(c)),
    [permissions]
  );

  return (
    <AuthContext.Provider
      value={{
        username,
        userId,
        permissions,
        isAuthenticated: !!username,
        loading,
        login,
        logout,
        hasPermission,
        hasAnyPermission,
      }}
    >
      {children}
    </AuthContext.Provider>
  );
}
