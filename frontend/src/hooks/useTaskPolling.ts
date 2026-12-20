"use client";

import { useEffect } from "react";
import { apiFetch, isApiError } from "@/lib/api";
import { isTerminalStatus } from "@/lib/task";
import type { TaskDetail, TaskListResponse } from "@/lib/types";
import { useAuthStore } from "@/stores/authStore";
import { selectActiveTaskCount, useTaskStore } from "@/stores/taskStore";

export const TASK_POLL_INTERVAL_MS = 1500;

export const TASK_QUERY_ERROR_MESSAGE = "状态刷新失败，正在重试";

/** 所有进行中的任务请求，切换用户或离开 main 分组时统一 abort */
const inFlightRequests = new Set<AbortController>();

function trackRequest(): AbortController {
  const controller = new AbortController();
  inFlightRequests.add(controller);
  return controller;
}

function untrackRequest(controller: AbortController): void {
  inFlightRequests.delete(controller);
}

export function abortAllTaskRequests(): void {
  inFlightRequests.forEach((controller) => controller.abort());
  inFlightRequests.clear();
}

function isAbortError(error: unknown): boolean {
  return error instanceof DOMException && error.name === "AbortError";
}

/**
 * 拉取单个任务详情：成功则覆盖该任务，失败只记录该任务的查询异常，
 * 不修改任务状态（查询异常 ≠ 任务失败）。
 */
export async function fetchTaskDetail(taskId: string, signal: AbortSignal): Promise<void> {
  const { upsertTask, setQueryError } = useTaskStore.getState();
  try {
    const detail = await apiFetch<TaskDetail>(`/api/tasks/${encodeURIComponent(taskId)}`, { signal });
    if (signal.aborted) {
      return;
    }
    upsertTask(detail);
    setQueryError(taskId, null);
  } catch (error) {
    if (signal.aborted || isAbortError(error)) {
      return;
    }
    // 401 已由 apiFetch 统一清理登录态并跳转，无需在此重复记录
    if (isApiError(error) && error.status === 401) {
      return;
    }
    setQueryError(taskId, TASK_QUERY_ERROR_MESSAGE);
  }
}

/** 拉取完整任务列表并整体替换；失败时向上抛出，由调用方决定提示方式 */
export async function fetchTaskList(signal: AbortSignal): Promise<void> {
  const data = await apiFetch<TaskListResponse>("/api/tasks", { signal });
  if (signal.aborted) {
    return;
  }
  useTaskStore.getState().replaceTasks(data.items);
}

/** 「立即刷新」按钮：单独重新拉取一个任务 */
export async function refreshTask(taskId: string): Promise<void> {
  const controller = trackRequest();
  try {
    await fetchTaskDetail(taskId, controller.signal);
  } finally {
    untrackRequest(controller);
  }
}

/**
 * 任务轮询：只有存在非终态任务时才启动定时器，每轮只请求活跃任务。
 * 在 (main)/layout.tsx 挂载一次，离开 main 分组即停止。
 */
export function useTaskPolling(): void {
  const userId = useAuthStore((state) => state.user?.userId ?? null);
  const activeTaskCount = useTaskStore(selectActiveTaskCount);
  const clearAll = useTaskStore((state) => state.clearAll);

  // 登录用户变化：丢弃所有在途请求、清空任务并重新拉取，避免串号
  useEffect(() => {
    abortAllTaskRequests();
    clearAll();

    if (userId === null) {
      return () => abortAllTaskRequests();
    }

    const controller = trackRequest();
    void fetchTaskList(controller.signal)
      .catch(() => {
        // 后台恢复失败不影响任何任务状态，历史页会展示自己的重试入口
      })
      .finally(() => untrackRequest(controller));

    return () => {
      controller.abort();
      untrackRequest(controller);
      abortAllTaskRequests();
      clearAll();
    };
  }, [userId, clearAll]);

  // 轮询循环：没有活跃任务时不启动定时器、不发请求
  useEffect(() => {
    if (activeTaskCount === 0) {
      return;
    }

    let timerId: number | null = null;
    let stopped = false;
    let roundController: AbortController | null = null;

    const clearTimer = () => {
      if (timerId !== null) {
        window.clearTimeout(timerId);
        timerId = null;
      }
    };

    function schedule(delay: number) {
      if (stopped) {
        return;
      }
      clearTimer();
      timerId = window.setTimeout(() => {
        void runRound();
      }, delay);
    }

    async function runRound() {
      timerId = null;
      if (stopped || document.visibilityState === "hidden") {
        return;
      }

      const { tasksById, order } = useTaskStore.getState();
      const activeTaskIds = order.filter((id) => {
        const task = tasksById[id];
        return task !== undefined && !isTerminalStatus(task.status);
      });
      if (activeTaskIds.length === 0) {
        return;
      }

      const controller = trackRequest();
      roundController = controller;
      await Promise.all(activeTaskIds.map((id) => fetchTaskDetail(id, controller.signal)));
      untrackRequest(controller);
      if (roundController === controller) {
        roundController = null;
      }
      // 被 abort 的轮次不再安排下一轮，避免覆盖新状态
      if (stopped || controller.signal.aborted) {
        return;
      }
      schedule(TASK_POLL_INTERVAL_MS);
    }

    const handleVisibilityChange = () => {
      if (document.visibilityState === "hidden") {
        clearTimer();
        roundController?.abort();
        return;
      }
      if (stopped) {
        return;
      }
      clearTimer();
      void runRound();
    };

    document.addEventListener("visibilitychange", handleVisibilityChange);
    schedule(TASK_POLL_INTERVAL_MS);

    return () => {
      stopped = true;
      clearTimer();
      document.removeEventListener("visibilitychange", handleVisibilityChange);
      roundController?.abort();
    };
  }, [activeTaskCount]);
}
