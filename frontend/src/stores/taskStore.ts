"use client";

import { create } from "zustand";
import type { TaskDetail, TaskSummary } from "@/lib/types";

/**
 * GET /api/tasks 只返回 TaskSummary（无 updatedAt / finishedAt），
 * 详情接口返回 TaskDetail；同一条记录可能来自两者，故扩展字段声明为可选。
 */
export type TrackedTask = TaskSummary & Partial<Pick<TaskDetail, "updatedAt" | "finishedAt">>;

interface TaskState {
  tasksById: Record<string, TrackedTask>;
  /** 按创建时间倒序的任务 id */
  order: string[];
  /** 每个任务各自的上次成功拉取时间，互不影响 */
  lastFetchedAtById: Record<string, number>;
  /** 每个任务各自的查询异常，查询失败不改变任务本身的状态 */
  queryErrorById: Record<string, string | null>;
  upsertTask: (task: TrackedTask) => void;
  replaceTasks: (tasks: TrackedTask[]) => void;
  setQueryError: (taskId: string, message: string | null) => void;
  clearAll: () => void;
}

function sortIdsByCreatedAtDesc(tasksById: Record<string, TrackedTask>): string[] {
  return Object.keys(tasksById).sort((leftId, rightId) => {
    const leftTime = new Date(tasksById[leftId].createdAt).getTime();
    const rightTime = new Date(tasksById[rightId].createdAt).getTime();
    if (leftTime !== rightTime) {
      return rightTime - leftTime;
    }
    return leftId.localeCompare(rightId);
  });
}

const EMPTY_STATE = {
  tasksById: {} as Record<string, TrackedTask>,
  order: [] as string[],
  lastFetchedAtById: {} as Record<string, number>,
  queryErrorById: {} as Record<string, string | null>,
};

export const useTaskStore = create<TaskState>((set) => ({
  ...EMPTY_STATE,

  upsertTask: (task) =>
    set((state) => {
      const tasksById = { ...state.tasksById, [task.id]: { ...state.tasksById[task.id], ...task } };
      return {
        tasksById,
        order: sortIdsByCreatedAtDesc(tasksById),
        lastFetchedAtById: { ...state.lastFetchedAtById, [task.id]: Date.now() },
      };
    }),

  replaceTasks: (tasks) =>
    set(() => {
      const fetchedAt = Date.now();
      const tasksById: Record<string, TrackedTask> = {};
      const lastFetchedAtById: Record<string, number> = {};
      for (const task of tasks) {
        tasksById[task.id] = task;
        lastFetchedAtById[task.id] = fetchedAt;
      }
      // 列表拉取成功说明这些任务数据是新鲜的，清空查询异常
      return { tasksById, order: sortIdsByCreatedAtDesc(tasksById), lastFetchedAtById, queryErrorById: {} };
    }),

  setQueryError: (taskId, message) =>
    set((state) => ({ queryErrorById: { ...state.queryErrorById, [taskId]: message } })),

  clearAll: () => set({ ...EMPTY_STATE }),
}));

export function selectActiveTaskCount(state: TaskState): number {
  return state.order.reduce((count, id) => {
    const task = state.tasksById[id];
    if (!task) {
      return count;
    }
    return task.status === "SUCCEEDED" || task.status === "FAILED" ? count : count + 1;
  }, 0);
}
