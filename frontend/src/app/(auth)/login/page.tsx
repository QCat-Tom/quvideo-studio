"use client";

import { useRouter } from "next/navigation";
import { useEffect, useState, type FormEvent } from "react";
import { Button } from "@/components/Button";
import { isApiError } from "@/lib/api";
import { useAuthStore } from "@/stores/authStore";

export default function LoginPage() {
  const router = useRouter();
  const user = useAuthStore((state) => state.user);
  const initialized = useAuthStore((state) => state.initialized);
  const login = useAuthStore((state) => state.login);
  const restore = useAuthStore((state) => state.restore);

  const [username, setUsername] = useState("");
  const [password, setPassword] = useState("");
  const [submitting, setSubmitting] = useState(false);
  const [errorMessage, setErrorMessage] = useState<string | null>(null);

  useEffect(() => {
    void restore();
  }, [restore]);

  useEffect(() => {
    if (initialized && user) {
      router.replace("/");
    }
  }, [initialized, user, router]);

  const handleSubmit = async (event: FormEvent<HTMLFormElement>) => {
    event.preventDefault();
    if (submitting) {
      return;
    }
    setErrorMessage(null);

    const trimmedUsername = username.trim();
    if (!trimmedUsername || !password) {
      setErrorMessage("请输入用户名和密码");
      return;
    }

    setSubmitting(true);
    try {
      await login(trimmedUsername, password);
      router.replace("/");
    } catch (error) {
      if (isApiError(error)) {
        if (error.code === "INVALID_CREDENTIALS") {
          setErrorMessage("用户名或密码错误");
        } else if (error.code === "NETWORK_ERROR") {
          setErrorMessage(error.message);
        } else {
          setErrorMessage(error.message || "登录失败，请稍后重试");
        }
      } else {
        setErrorMessage("登录失败，请稍后重试");
      }
    } finally {
      setSubmitting(false);
    }
  };

  if (!initialized || user) {
    return (
      <div className="grid min-h-screen place-items-center text-sm text-muted" role="status">
        正在检查登录状态…
      </div>
    );
  }

  return (
    <main className="relative grid min-h-screen place-items-center overflow-hidden px-4 py-10">
      <div
        aria-hidden="true"
        className="pointer-events-none absolute inset-0 bg-[radial-gradient(circle_at_50%_-10%,rgba(123,163,0,0.18),transparent_55%)]"
      />
      <div className="relative w-full max-w-sm">
        <div className="mb-8 flex flex-col items-center text-center">
          <span
            aria-hidden="true"
            className="grid h-12 w-12 place-items-center rounded-2xl bg-brand text-lg font-bold text-canvas"
          >
            影
          </span>
          <h1 className="mt-4 text-xl font-semibold text-ink">小影素材站</h1>
          <p className="mt-1.5 text-sm text-muted">登录后浏览模板并开始制作</p>
        </div>

        <form
          onSubmit={(event) => void handleSubmit(event)}
          className="rounded-card border border-line bg-surface p-6 shadow-[0_18px_50px_-24px_rgba(0,0,0,0.9)]"
        >
          <div className="space-y-4">
            <div>
              <label htmlFor="username" className="mb-1.5 block text-xs text-muted">
                用户名
              </label>
              <input
                id="username"
                name="username"
                type="text"
                autoComplete="username"
                value={username}
                onChange={(event) => setUsername(event.target.value)}
                placeholder="请输入用户名"
                className="h-11 w-full rounded-xl border border-line bg-canvas px-3.5 text-sm text-ink placeholder:text-muted/60 focus:border-brand focus-visible:outline-none"
              />
            </div>
            <div>
              <label htmlFor="password" className="mb-1.5 block text-xs text-muted">
                密码
              </label>
              <input
                id="password"
                name="password"
                type="password"
                autoComplete="current-password"
                value={password}
                onChange={(event) => setPassword(event.target.value)}
                placeholder="请输入密码"
                className="h-11 w-full rounded-xl border border-line bg-canvas px-3.5 text-sm text-ink placeholder:text-muted/60 focus:border-brand focus-visible:outline-none"
              />
            </div>
          </div>

          {errorMessage ? (
            <p role="alert" className="mt-4 rounded-lg bg-danger/10 px-3 py-2 text-xs text-danger">
              {errorMessage}
            </p>
          ) : null}

          <Button type="submit" className="mt-6 w-full" disabled={submitting}>
            {submitting ? "登录中…" : "登录"}
          </Button>
        </form>
      </div>
    </main>
  );
}
