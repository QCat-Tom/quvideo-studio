"use client";

import Image from "next/image";
import { StatusBadge } from "@/components/StatusBadge";
import { refreshTask } from "@/hooks/useTaskPolling";
import { formatDateTime, TASK_STAGE_LABELS } from "@/lib/task";
import { useTaskStore } from "@/stores/taskStore";
import type { TaskStatus, TaskSummary } from "@/lib/types";

const PLACEHOLDER_LABELS: Record<TaskStatus, string> = {
  QUEUED: "等待处理",
  PROCESSING: "处理中",
  SUCCEEDED: "无结果",
  FAILED: "未生成",
};

interface TaskCardProps {
  task: TaskSummary;
  /** 传入时，成功任务的缩略图变为可点击预览的按钮 */
  onPreview?: (task: TaskSummary) => void;
}

export function TaskCard({ task, onPreview }: TaskCardProps) {
  // 查询异常按任务独立存放，只影响当前卡片，且不改变任务状态
  const queryError = useTaskStore((state) => state.queryErrorById[task.id] ?? null);
  const resultUrl = task.resultUrl;
  const canPreview = task.status === "SUCCEEDED" && resultUrl !== null && onPreview !== undefined;

  return (
    <article className="rounded-card border border-line bg-surface p-4">
      <div className="flex gap-3">
        <div className="relative aspect-[4/3] w-24 shrink-0 overflow-hidden rounded-xl border border-line bg-canvas sm:w-28">
          {canPreview ? (
            <button
              type="button"
              onClick={() => onPreview(task)}
              aria-label={`预览${task.templateTitle}的制作结果`}
              className="group block h-full w-full"
            >
              <Image
                src={resultUrl}
                alt={`${task.templateTitle}的制作结果`}
                fill
                sizes="112px"
                className="object-cover transition-transform duration-300 group-hover:scale-105"
              />
            </button>
          ) : (
            <span className="grid h-full w-full place-items-center px-2 text-center text-[11px] leading-4 text-muted">
              {PLACEHOLDER_LABELS[task.status]}
            </span>
          )}
        </div>

        <div className="min-w-0 flex-1">
          <div className="flex items-center justify-between gap-2">
            <StatusBadge status={task.status} />
            <span className="text-xs text-muted">#{task.id.slice(0, 8)}</span>
          </div>

          <p className="mt-2 truncate text-sm font-medium text-ink">{task.templateTitle}</p>
          <p className="mt-1 text-xs text-muted">创建于 {formatDateTime(task.createdAt)}</p>

          {task.status === "QUEUED" ? (
            <p className="mt-2 text-xs text-muted">已受理，正在等待处理</p>
          ) : null}

          {task.status === "PROCESSING" && task.currentStage ? (
            <p className="mt-2 text-xs text-warning">当前阶段：{TASK_STAGE_LABELS[task.currentStage]}</p>
          ) : null}

          {task.status === "FAILED" ? (
            <p className="mt-2 rounded-lg bg-danger/10 px-2.5 py-1.5 text-xs leading-5 text-danger">
              {task.failureStage ? `${TASK_STAGE_LABELS[task.failureStage]}失败：` : "失败原因："}
              {task.failureReason ?? "任务执行失败"}
            </p>
          ) : null}

          {task.status === "SUCCEEDED" && resultUrl ? (
            <a
              href={resultUrl}
              target="_blank"
              rel="noreferrer"
              className="mt-2 inline-block max-w-full truncate text-xs text-brand transition-colors hover:text-brand-hover hover:underline"
            >
              查看结果 {resultUrl}
            </a>
          ) : null}
        </div>
      </div>

      {queryError ? (
        <div
          role="status"
          className="mt-3 flex flex-wrap items-center justify-between gap-2 rounded-lg bg-warning/10 px-2.5 py-2 text-xs text-warning"
        >
          <span>{queryError}</span>
          <button
            type="button"
            onClick={() => void refreshTask(task.id)}
            className="h-6 rounded-md border border-warning/40 px-2 text-xs text-warning transition-colors hover:bg-warning/15"
          >
            立即刷新
          </button>
        </div>
      ) : null}
    </article>
  );
}
