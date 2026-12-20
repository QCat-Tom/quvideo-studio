import { beforeEach, describe, expect, it } from "vitest";
import { selectActiveTaskCount, useTaskStore } from "@/stores/taskStore";
import { makeTaskSummary } from "@/test/fixtures";

describe("taskStore", () => {
  beforeEach(() => {
    useTaskStore.getState().clearAll();
  });

  it("多个任务各自保存状态，互不覆盖", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-a", createdAt: "2026-12-20T10:00:00" }));
    useTaskStore.getState().upsertTask(
      makeTaskSummary({
        id: "task-b",
        status: "PROCESSING",
        currentStage: "GENERATE",
        createdAt: "2026-12-20T10:00:05",
      }),
    );

    const state = useTaskStore.getState();
    expect(state.tasksById["task-a"].status).toBe("QUEUED");
    expect(state.tasksById["task-b"].status).toBe("PROCESSING");
    expect(state.tasksById["task-b"].currentStage).toBe("GENERATE");
    expect(state.order).toEqual(["task-b", "task-a"]);
  });

  it("一个任务的查询异常不会影响其他任务", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-a" }));
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-b", status: "PROCESSING", currentStage: "CHECK" }));

    useTaskStore.getState().setQueryError("task-a", "状态刷新失败，正在重试");

    const state = useTaskStore.getState();
    expect(state.queryErrorById["task-a"]).toBe("状态刷新失败，正在重试");
    expect(state.queryErrorById["task-b"]).toBeUndefined();
    expect(state.tasksById["task-b"].status).toBe("PROCESSING");
  });

  it("查询异常不改变任务状态", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-a", status: "PROCESSING", currentStage: "CHECK" }));

    useTaskStore.getState().setQueryError("task-a", "状态刷新失败，正在重试");

    expect(useTaskStore.getState().tasksById["task-a"].status).toBe("PROCESSING");
  });

  it("列表整体刷新成功后清空历史查询异常", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-a" }));
    useTaskStore.getState().setQueryError("task-a", "状态刷新失败，正在重试");

    useTaskStore.getState().replaceTasks([makeTaskSummary({ id: "task-a", status: "SUCCEEDED", resultUrl: "/results/task-a.png" })]);

    const state = useTaskStore.getState();
    expect(state.queryErrorById).toEqual({});
    expect(state.tasksById["task-a"].status).toBe("SUCCEEDED");
  });

  it("活跃任务计数只包含未结束的任务", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-queued", status: "QUEUED" }));
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-processing", status: "PROCESSING" }));
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-succeeded", status: "SUCCEEDED" }));
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-failed", status: "FAILED" }));

    expect(selectActiveTaskCount(useTaskStore.getState())).toBe(2);
  });

  it("clearAll 清空任务与查询异常", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-a" }));
    useTaskStore.getState().setQueryError("task-a", "状态刷新失败，正在重试");

    useTaskStore.getState().clearAll();

    const state = useTaskStore.getState();
    expect(state.tasksById).toEqual({});
    expect(state.order).toEqual([]);
    expect(state.queryErrorById).toEqual({});
  });
});
