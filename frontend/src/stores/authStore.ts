"use client";

import { create } from "zustand";
import { apiFetch, AUTH_UNAUTHORIZED_EVENT } from "@/lib/api";
import type { AuthUser } from "@/lib/types";

interface AuthState {
  user: AuthUser | null;
  loading: boolean;
  initialized: boolean;
  login: (username: string, password: string) => Promise<void>;
  logout: () => Promise<void>;
  restore: () => Promise<void>;
}

export const useAuthStore = create<AuthState>((set, get) => ({
  user: null,
  loading: false,
  initialized: false,

  login: async (username, password) => {
    set({ loading: true });
    try {
      const user = await apiFetch<AuthUser>("/api/auth/login", {
        method: "POST",
        body: JSON.stringify({ username, password }),
      });
      set({ user, loading: false, initialized: true });
    } catch (error) {
      set({ loading: false });
      throw error;
    }
  },

  logout: async () => {
    try {
      await apiFetch<void>("/api/auth/logout", { method: "POST" });
    } finally {
      set({ user: null, loading: false, initialized: true });
    }
  },

  restore: async () => {
    if (get().initialized || get().loading) {
      return;
    }
    set({ loading: true });
    try {
      const user = await apiFetch<AuthUser>("/api/auth/me");
      set({ user, loading: false, initialized: true });
    } catch {
      set({ user: null, loading: false, initialized: true });
    }
  },
}));

if (typeof window !== "undefined") {
  window.addEventListener(AUTH_UNAUTHORIZED_EVENT, () => {
    useAuthStore.setState({ user: null, loading: false, initialized: true });
  });
}
