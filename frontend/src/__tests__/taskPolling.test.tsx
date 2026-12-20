import { act, renderHook } from "@testing-library/react";
import { afterEach, beforeEach, describe, expect, it, vi } from "vitest";
import { ApiError, apiFetch } from "@/lib/api";
import {
  TASK_POLL_INTERVAL_MS,
  TASK_QUERY_ERROR_MESSAGE,
  fetchTaskDetail,
  fetchTaskList,
  useTaskPolling,
} from "@/hooks/useTaskPolling";
import { useAuthStore } from "@/stores/authStore";
import { useTaskStore } from "@/stores/taskStore";
import { makeTaskDetail, makeTaskSummary } from "@/test/fixtures";
import type { TaskListResponse } from "@/lib/types";

vi.mock("@/lib/api", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/lib/api")>();
  return { ...actual, apiFetch: vi.fn() };
});

function detailCallCount(): number {
  return vi
    .mocked(apiFetch)
    .mock.calls.filter(([path]) => String(path).startsWith("/api/tasks/")).length;
}

describe("任务查询", () => {
  beforeEach(() => {
    useTaskStore.getState().clearAll();
    useAuthStore.setState({ user: { userId: 1, username: "demo", displayName: "演示用户" } });
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("查询失败只记录查询异常，不把任务标记为失败", async () => {
    const task = makeTaskSummary({ id: "task-query" });
    useTaskStore.getState().upsertTask(task);
    vi.mocked(apiFetch).mockRejectedValueOnce(new ApiError(0, "NETWORK_ERROR", "无法连接服务器"));

    await fetchTaskDetail(task.id, new AbortController().signal);

    const state = useTaskStore.getState();
    expect(state.tasksById[task.id].status).toBe("QUEUED");
    expect(state.queryErrorById[task.id]).toBe(TASK_QUERY_ERROR_MESSAGE);
  });

  it("刷新一个任务不会覆盖其他任务", async () => {
    const first = makeTaskSummary({ id: "task-a", status: "PROCESSING", currentStage: "CHECK" });
    const second = makeTaskSummary({ id: "task-b", status: "PROCESSING", currentStage: "CHECK" });
    useTaskStore.getState().upsertTask(first);
    useTaskStore.getState().upsertTask(second);
    vi.mocked(apiFetch).mockResolvedValueOnce(
      makeTaskDetail({
        id: "task-a",
        status: "SUCCEEDED",
        currentStage: "FINISHED",
        resultUrl: "/results/task-a.png",
        finishedAt: "2026-12-20T10:00:09",
      }),
    );

    await fetchTaskDetail("task-a", new AbortController().signal);

    const state = useTaskStore.getState();
    expect(state.tasksById["task-a"].status).toBe("SUCCEEDED");
    expect(state.tasksById["task-b"].status).toBe("PROCESSING");
    expect(state.tasksById["task-b"].currentStage).toBe("CHECK");
    expect(state.queryErrorById["task-b"]).toBeUndefined();
  });

  it("列表刷新成功后清空查询异常", async () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-a" }));
    useTaskStore.getState().setQueryError("task-a", TASK_QUERY_ERROR_MESSAGE);
    vi.mocked(apiFetch).mockResolvedValueOnce({
      items: [makeTaskSummary({ id: "task-a", status: "SUCCEEDED", resultUrl: "/results/task-a.png" })],
    } satisfies TaskListResponse);

    await fetchTaskList(new AbortController().signal);

    const state = useTaskStore.getState();
    expect(state.queryErrorById).toEqual({});
    expect(state.tasksById["task-a"].status).toBe("SUCCEEDED");
  });
});

describe("轮询生命周期", () => {
  beforeEach(() => {
    useTaskStore.getState().clearAll();
    useAuthStore.setState({ user: { userId: 1, username: "demo", displayName: "演示用户" } });
  });

  afterEach(() => {
    vi.useRealTimers();
  });

  it("没有待处理任务时不发起任务详情轮询", async () => {
    vi.useFakeTimers();
    vi.mocked(apiFetch).mockResolvedValue({ items: [] } satisfies TaskListResponse);

    renderHook(() => useTaskPolling());
    await act(async () => {
      await vi.advanceTimersByTimeAsync(TASK_POLL_INTERVAL_MS * 3);
    });

    expect(detailCallCount()).toBe(0);
  });

  it("任务进入终态后停止自动跟踪", async () => {
    vi.useFakeTimers();
    const processing = makeTaskSummary({ id: "task-poll", status: "PROCESSING", currentStage: "GENERATE" });
    vi.mocked(apiFetch).mockImplementation((path) => {
      if (path === "/api/tasks") {
        return Promise.resolve({ items: [processing] } satisfies TaskListResponse);
      }
      return Promise.resolve(
        makeTaskDetail({
          id: "task-poll",
          status: "SUCCEEDED",
          currentStage: "FINISHED",
          resultUrl: "/results/task-poll.png",
          finishedAt: "2026-12-20T10:00:09",
        }),
      );
    });

    renderHook(() => useTaskPolling());
    await act(async () => {
      await vi.advanceTimersByTimeAsync(TASK_POLL_INTERVAL_MS + 200);
    });

    expect(detailCallCount()).toBe(1);
    expect(useTaskStore.getState().tasksById["task-poll"].status).toBe("SUCCEEDED");

    await act(async () => {
      await vi.advanceTimersByTimeAsync(TASK_POLL_INTERVAL_MS * 4);
    });

    expect(detailCallCount()).toBe(1);
  });
});
