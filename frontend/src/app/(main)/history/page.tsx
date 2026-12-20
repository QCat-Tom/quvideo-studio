"use client";

import Image from "next/image";
import Link from "next/link";
import { useCallback, useEffect, useMemo, useRef, useState } from "react";
import { EmptyState } from "@/components/EmptyState";
import { ErrorState } from "@/components/ErrorState";
import { Skeleton } from "@/components/Skeleton";
import { TaskCard } from "@/components/TaskCard";
import { fetchTaskList } from "@/hooks/useTaskPolling";
import { isApiError } from "@/lib/api";
import { useTaskStore, type TrackedTask } from "@/stores/taskStore";
import type { TaskSummary } from "@/lib/types";

type LoadStatus = "loading" | "success" | "error";
type TaskFilter = "all" | "active" | "succeeded" | "failed";

const FILTERS: { value: TaskFilter; label: string }[] = [
  { value: "all", label: "全部" },
  { value: "active", label: "进行中" },
  { value: "succeeded", label: "已完成" },
  { value: "failed", label: "失败" },
];

const SKELETON_COUNT = 3;

function matchesFilter(task: TaskSummary, filter: TaskFilter): boolean {
  switch (filter) {
    case "active":
      return task.status === "QUEUED" || task.status === "PROCESSING";
    case "succeeded":
      return task.status === "SUCCEEDED";
    case "failed":
      return task.status === "FAILED";
    default:
      return true;
  }
}

function HistorySkeleton() {
  return (
    <div role="status" aria-label="正在加载制作记录" className="flex flex-col gap-3">
      <span className="sr-only">正在加载制作记录…</span>
      {Array.from({ length: SKELETON_COUNT }, (_, index) => (
        <div key={index} className="flex gap-3 rounded-card border border-line bg-surface p-4">
          <Skeleton className="aspect-[4/3] w-24 shrink-0 sm:w-28" />
          <div className="flex-1">
            <Skeleton className="h-5 w-20" />
            <Skeleton className="mt-3 h-4 w-1/3" />
            <Skeleton className="mt-2 h-3 w-2/5" />
          </div>
        </div>
      ))}
    </div>
  );
}

interface ResultPreviewDialogProps {
  task: TaskSummary;
  onClose: () => void;
}

function ResultPreviewDialog({ task, onClose }: ResultPreviewDialogProps) {
  const closeButtonRef = useRef<HTMLButtonElement>(null);
  const resultUrl = task.resultUrl;

  useEffect(() => {
    closeButtonRef.current?.focus();
  }, []);

  useEffect(() => {
    const handleKeyDown = (event: KeyboardEvent) => {
      if (event.key === "Escape") {
        event.preventDefault();
        onClose();
      }
    };
    document.addEventListener("keydown", handleKeyDown);
    return () => document.removeEventListener("keydown", handleKeyDown);
  }, [onClose]);

  if (!resultUrl) {
    return null;
  }

  return (
    <div className="fixed inset-0 z-50 flex items-center justify-center p-4">
      <div aria-hidden="true" className="absolute inset-0 bg-black/70" />
      <div
        role="dialog"
        aria-modal="true"
        aria-label={`${task.templateTitle}的制作结果`}
        className="relative w-full max-w-3xl rounded-card border border-line bg-surface p-4"
      >
        <div className="flex items-start justify-between gap-3">
          <div className="min-w-0">
            <p className="truncate text-sm font-medium text-ink">{task.templateTitle}</p>
            <p className="mt-0.5 text-xs text-muted">#{task.id.slice(0, 8)}</p>
          </div>
          <button
            ref={closeButtonRef}
            type="button"
            onClick={onClose}
            aria-label="关闭预览"
            className="grid h-8 w-8 shrink-0 place-items-center rounded-lg border border-line text-muted transition-colors hover:bg-surface-hover hover:text-ink"
          >
            <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.8" className="h-4 w-4">
              <path d="m6 6 12 12M18 6 6 18" strokeLinecap="round" />
            </svg>
          </button>
        </div>

        <div className="relative mt-3 aspect-[4/3] w-full overflow-hidden rounded-xl bg-canvas">
          <Image
            src={resultUrl}
            alt={`${task.templateTitle}的制作结果`}
            fill
            sizes="(max-width: 768px) 100vw, 768px"
            className="object-contain"
          />
        </div>
      </div>
    </div>
  );
}

export default function HistoryPage() {
  const order = useTaskStore((state) => state.order);
  const tasksById = useTaskStore((state) => state.tasksById);

  const [status, setStatus] = useState<LoadStatus>("loading");
  const [errorMessage, setErrorMessage] = useState("");
  const [reloadKey, setReloadKey] = useState(0);
  const [filter, setFilter] = useState<TaskFilter>("all");
  const [previewTaskId, setPreviewTaskId] = useState<string | null>(null);
  const previewTriggerRef = useRef<HTMLElement | null>(null);

  // 挂载即拉取全部历史，非终态任务由 layout 的轮询自动接管
  useEffect(() => {
    const controller = new AbortController();
    setStatus("loading");
    setErrorMessage("");

    fetchTaskList(controller.signal)
      .then(() => {
        if (!controller.signal.aborted) {
          setStatus("success");
        }
      })
      .catch((error: unknown) => {
        if (controller.signal.aborted || (error instanceof DOMException && error.name === "AbortError")) {
          return;
        }
        // 列表查询失败只影响列表提示，不改动任何任务状态
        setErrorMessage(isApiError(error) ? error.message : "任务列表加载失败，请稍后重试");
        setStatus("error");
      });

    return () => controller.abort();
  }, [reloadKey]);

  const tasks = useMemo(
    () => order.map((id) => tasksById[id]).filter((task): task is TrackedTask => task !== undefined),
    [order, tasksById],
  );

  const counts = useMemo(
    () => ({
      all: tasks.length,
      active: tasks.filter((task) => matchesFilter(task, "active")).length,
      succeeded: tasks.filter((task) => matchesFilter(task, "succeeded")).length,
      failed: tasks.filter((task) => matchesFilter(task, "failed")).length,
    }),
    [tasks],
  );

  const visibleTasks = useMemo(() => tasks.filter((task) => matchesFilter(task, filter)), [tasks, filter]);

  const openPreview = useCallback((task: TaskSummary) => {
    previewTriggerRef.current = document.activeElement instanceof HTMLElement ? document.activeElement : null;
    setPreviewTaskId(task.id);
  }, []);

  const closePreview = useCallback(() => {
    setPreviewTaskId(null);
    previewTriggerRef.current?.focus();
    previewTriggerRef.current = null;
  }, []);

  const previewTask = previewTaskId ? tasksById[previewTaskId] : undefined;

  return (
    <section className="mx-auto max-w-3xl">
      <div className="mb-6 flex flex-wrap items-baseline justify-between gap-3">
        <div>
          <h1 className="text-2xl font-semibold text-ink">我的制作</h1>
          <p className="mt-1.5 text-sm text-muted">任务在后台异步处理，状态会自动刷新</p>
        </div>
        <Link href="/" className="text-sm text-muted transition-colors hover:text-ink">
          去制作 →
        </Link>
      </div>

      <div role="tablist" aria-label="任务筛选" className="mb-6 flex flex-wrap gap-2">
        {FILTERS.map((item) => {
          const active = item.value === filter;
          return (
            <button
              key={item.value}
              type="button"
              role="tab"
              aria-selected={active}
              onClick={() => setFilter(item.value)}
              className={`h-8 rounded-full px-4 text-xs font-medium transition-colors ${
                active
                  ? "bg-ink text-canvas"
                  : "border border-line bg-surface text-muted hover:bg-surface-hover hover:text-ink"
              }`}
            >
              {item.label}（{counts[item.value]}）
            </button>
          );
        })}
      </div>

      {status === "loading" ? <HistorySkeleton /> : null}

      {status === "error" ? (
        <ErrorState message={errorMessage} onRetry={() => setReloadKey((key) => key + 1)} />
      ) : null}

      {status === "success" && tasks.length === 0 ? (
        <EmptyState
          title="还没有制作记录"
          description="选择一个模板，上传素材后即可开始制作。"
          action={
            <Link
              href="/"
              className="inline-flex h-9 items-center rounded-xl bg-brand px-3.5 text-xs font-medium text-canvas transition-colors hover:bg-brand-hover"
            >
              去选择模板
            </Link>
          }
        />
      ) : null}

      {status === "success" && tasks.length > 0 && visibleTasks.length === 0 ? (
        <EmptyState title="没有符合筛选条件的任务" description="换一个筛选条件看看。" />
      ) : null}

      {status === "success" && visibleTasks.length > 0 ? (
        <div className="flex flex-col gap-3">
          {visibleTasks.map((task) => (
            <TaskCard key={task.id} task={task} onPreview={openPreview} />
          ))}
        </div>
      ) : null}

      {previewTask ? <ResultPreviewDialog task={previewTask} onClose={closePreview} /> : null}
    </section>
  );
}
