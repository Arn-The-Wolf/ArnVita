import { createContext, useContext, useEffect, useMemo, useState, type ReactNode } from "react";
import { apiClient, setToken } from "./api";
import type { AuthResponse, Role, UserSummary } from "./types";

type AuthState = {
  user: UserSummary | null;
  loading: boolean;
  login: (email: string, password: string) => Promise<UserSummary>;
  register: (payload: Record<string, string>) => Promise<UserSummary>;
  logout: () => Promise<void>;
};

const AuthContext = createContext<AuthState | undefined>(undefined);

export function dashboardPath(role: Role) {
  switch (role) {
    case "ADMIN":
      return "/(admin)";
    case "DOCTOR":
      return "/(doctor)";
    case "NURSE":
      return "/(nurse)";
    default:
      return "/(patient)";
  }
}

export function AuthProvider({ children }: { children: ReactNode }) {
  const [user, setUser] = useState<UserSummary | null>(null);
  const [loading, setLoading] = useState(true);

  useEffect(() => {
    apiClient
      .get<UserSummary>("/api/auth/me")
      .then(setUser)
      .catch(() => setUser(null))
      .finally(() => setLoading(false));
  }, []);

  const value = useMemo<AuthState>(
    () => ({
      user,
      loading,
      login: async (email, password) => {
        const auth = await apiClient.post<AuthResponse>("/api/auth/login", { email, password });
        await setToken(auth.token);
        setUser(auth.user);
        return auth.user;
      },
      register: async (payload) => {
        const auth = await apiClient.post<AuthResponse>("/api/auth/register", payload);
        await setToken(auth.token);
        setUser(auth.user);
        return auth.user;
      },
      logout: async () => {
        await setToken(null);
        setUser(null);
      },
    }),
    [user, loading],
  );

  return <AuthContext.Provider value={value}>{children}</AuthContext.Provider>;
}

export function useAuth() {
  const ctx = useContext(AuthContext);
  if (!ctx) {
    throw new Error("useAuth must be used within AuthProvider");
  }
  return ctx;
}
