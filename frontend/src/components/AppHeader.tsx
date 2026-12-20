"use client";

import Link from "next/link";
import { useRouter } from "next/navigation";
import { useState } from "react";
import { useAuthStore } from "@/stores/authStore";

export function AppHeader() {
  const router = useRouter();
  const user = useAuthStore((state) => state.user);
  const logout = useAuthStore((state) => state.logout);
  const [loggingOut, setLoggingOut] = useState(false);

  const handleLogout = async () => {
    if (loggingOut) {
      return;
    }
    setLoggingOut(true);
    try {
      await logout();
    } catch {
      // 退出接口失败也清空本地登录态，由登录页重新认证
    } finally {
      setLoggingOut(false);
      router.replace("/login");
    }
  };

  return (
    <header className="sticky top-0 z-30 border-b border-line bg-canvas/85 backdrop-blur">
      <div className="mx-auto flex h-16 w-full max-w-[1400px] items-center justify-between px-4 sm:px-6 lg:px-8">
        <Link href="/" className="flex items-center gap-2.5" aria-label="返回模板列表">
          <span
            aria-hidden="true"
            className="grid h-9 w-9 place-items-center rounded-xl bg-brand text-sm font-bold text-canvas"
          >
            影
          </span>
          <span className="text-base font-semibold tracking-wide text-ink">小影素材站</span>
        </Link>

        <div className="flex items-center gap-3">
          <span className="hidden items-center gap-2 text-sm text-muted sm:flex">
            <span
              aria-hidden="true"
              className="grid h-7 w-7 place-items-center rounded-full bg-surface-hover text-xs font-medium text-ink"
            >
              {user?.displayName.slice(0, 1) ?? "?"}
            </span>
            {user?.displayName}
          </span>
          <button
            type="button"
            onClick={() => void handleLogout()}
            disabled={loggingOut}
            className="h-9 rounded-full border border-line px-4 text-xs text-muted transition-colors hover:bg-surface-hover hover:text-ink disabled:cursor-not-allowed disabled:opacity-50"
          >
            {loggingOut ? "退出中…" : "退出登录"}
          </button>
        </div>
      </div>
    </header>
  );
}
