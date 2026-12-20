import type { TaskDetail, TaskSummary } from "@/lib/types";

export function makeTaskSummary(overrides: Partial<TaskSummary> = {}): TaskSummary {
  return {
    id: "task-1",
    templateId: "demo-postcard",
    templateTitle: "夏日明信片",
    templateCoverUrl: "/demo/templates/demo-postcard.png",
    status: "QUEUED",
    currentStage: null,
    failureStage: null,
    failureReason: null,
    resultUrl: null,
    createdAt: "2026-12-20T10:00:00",
    ...overrides,
  };
}

export function makeTaskDetail(overrides: Partial<TaskDetail> = {}): TaskDetail {
  return {
    ...makeTaskSummary(overrides),
    updatedAt: "2026-12-20T10:00:01",
    finishedAt: null,
    ...overrides,
  };
}
