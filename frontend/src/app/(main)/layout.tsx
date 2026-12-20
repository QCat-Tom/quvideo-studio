"use client";

import { useRouter } from "next/navigation";
import { useEffect, type ReactNode } from "react";
import { AppHeader } from "@/components/AppHeader";
import { useTaskPolling } from "@/hooks/useTaskPolling";
import { useAuthStore } from "@/stores/authStore";

export default function MainLayout({ children }: { children: ReactNode }) {
  const router = useRouter();
  const user = useAuthStore((state) => state.user);
  const loading = useAuthStore((state) => state.loading);
  const initialized = useAuthStore((state) => state.initialized);
  const restore = useAuthStore((state) => state.restore);

  // 主页面共用同一处轮询：进入任意主页面都能恢复任务跟踪，离开 main 分组即清理
  useTaskPolling();

  useEffect(() => {
    void restore();
  }, [restore]);

  useEffect(() => {
    if (initialized && !user) {
      router.replace("/login");
    }
  }, [initialized, user, router]);

  if (!initialized || loading || !user) {
    return (
      <div className="grid min-h-screen place-items-center text-sm text-muted" role="status">
        正在加载…
      </div>
    );
  }

  return (
    <div className="min-h-screen">
      <AppHeader />
      <main className="mx-auto w-full max-w-[1400px] px-4 py-8 sm:px-6 lg:px-8">{children}</main>
    </div>
  );
}
