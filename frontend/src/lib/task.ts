import type { TaskStage, TaskStatus } from "@/lib/types";

export const TASK_STAGE_LABELS: Record<TaskStage, string> = {
  CHECK: "素材检查",
  GENERATE: "模拟生成",
  FINALIZE: "结果整理",
  FINISHED: "全部完成",
};

export function isTerminalStatus(status: TaskStatus): boolean {
  return status === "SUCCEEDED" || status === "FAILED";
}

export function formatDateTime(value: string): string {
  const date = new Date(value);
  if (Number.isNaN(date.getTime())) {
    return value;
  }
  const pad = (part: number) => String(part).padStart(2, "0");
  return `${date.getFullYear()}-${pad(date.getMonth() + 1)}-${pad(date.getDate())} ${pad(date.getHours())}:${pad(date.getMinutes())}`;
}
