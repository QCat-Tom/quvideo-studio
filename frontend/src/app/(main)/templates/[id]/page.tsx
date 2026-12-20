"use client";

import Image from "next/image";
import Link from "next/link";
import { useParams } from "next/navigation";
import { useEffect, useMemo, useRef, useState } from "react";
import { Button } from "@/components/Button";
import { EmptyState } from "@/components/EmptyState";
import { ErrorState } from "@/components/ErrorState";
import { Skeleton } from "@/components/Skeleton";
import { TaskCard } from "@/components/TaskCard";
import {
  createIdleUploadSlot,
  UploadSlot,
  type UploadSlotState,
} from "@/components/UploadSlot";
import { apiFetch, isApiError } from "@/lib/api";
import { useTaskStore, type TrackedTask } from "@/stores/taskStore";
import type {
  AssetUploadResponse,
  TaskAccepted,
  TemplateDetail,
} from "@/lib/types";

type PageStatus = "loading" | "success" | "notFound" | "error";

const MIME_LABELS: Record<string, string> = {
  "image/jpeg": "JPG",
  "image/png": "PNG",
};

function createIdleSlots(count: number): UploadSlotState[] {
  return Array.from({ length: count }, () => createIdleUploadSlot());
}

function replaceSlot(slots: UploadSlotState[], index: number, next: UploadSlotState): UploadSlotState[] {
  return slots.map((slot, slotIndex) => (slotIndex === index ? next : slot));
}

function formatMegabytes(bytes: number): string {
  const megabytes = bytes / (1024 * 1024);
  return `${Number.isInteger(megabytes) ? megabytes : megabytes.toFixed(1)} MB`;
}

function mapUploadError(error: unknown, maxFileSizeBytes: number): string {
  if (!isApiError(error)) {
    return "上传失败，请重试";
  }
  switch (error.code) {
    case "FILE_TYPE_NOT_ALLOWED":
      return "仅支持 JPG/PNG 图片";
    case "FILE_TOO_LARGE":
      return `图片超过 ${formatMegabytes(maxFileSizeBytes)}`;
    case "EMPTY_FILE":
      return "图片内容为空，请重新选择";
    case "TEMPLATE_NOT_FOUND":
      return "模板不存在或已下线";
    case "UNAUTHORIZED":
      return "登录已失效，请重新登录";
    case "NETWORK_ERROR":
      return "上传失败，请重试";
    default:
      return "上传失败，请重试";
  }
}

function mapSubmitError(error: unknown): string {
  if (!isApiError(error)) {
    return "提交失败，请稍后重试";
  }
  switch (error.code) {
    case "TEMPLATE_NOT_FOUND":
      return "模板不存在或已下线，请返回列表重新选择";
    case "ASSET_COUNT_MISMATCH":
      return "素材数量与模板要求不符，请重新上传后再提交";
    case "ASSET_INVALID":
      return "部分素材已失效，请重新上传后再提交";
    case "VALIDATION_FAILED":
      return "提交参数有误，请检查素材后重试";
    case "UNAUTHORIZED":
      return "登录已失效，请重新登录";
    case "NETWORK_ERROR":
      return "提交失败，请检查网络后重试";
    default:
      return "提交失败，请稍后重试";
  }
}

function DetailSkeleton() {
  return (
    <section
      aria-busy="true"
      aria-label="正在加载模板详情"
      className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_380px] lg:items-start"
    >
      <div>
        <Skeleton className="h-4 w-24" />
        <Skeleton className="mt-4 h-7 w-1/2" />
        <Skeleton className="mt-4 aspect-[4/3] w-full rounded-card" />
        <Skeleton className="mt-4 h-4 w-full" />
        <Skeleton className="mt-2 h-4 w-2/3" />
        <Skeleton className="mt-8 h-64 w-full rounded-card" />
      </div>
      <Skeleton className="h-72 w-full rounded-card" />
    </section>
  );
}

export default function TemplateDetailPage() {
  const params = useParams<{ id: string }>();
  const templateId = params.id;

  const [template, setTemplate] = useState<TemplateDetail | null>(null);
  const [status, setStatus] = useState<PageStatus>("loading");
  const [errorMessage, setErrorMessage] = useState("");
  const [reloadKey, setReloadKey] = useState(0);

  const [slots, setSlots] = useState<UploadSlotState[]>([]);
  const [submitting, setSubmitting] = useState(false);
  const [submitError, setSubmitError] = useState("");
  const [submitNotice, setSubmitNotice] = useState("");

  const taskOrder = useTaskStore((state) => state.order);
  const tasksById = useTaskStore((state) => state.tasksById);
  const upsertTask = useTaskStore((state) => state.upsertTask);

  // 复用全局任务状态中心：只展示当前模板的任务，轮询由 main layout 统一负责
  const templateTasks = useMemo(
    () =>
      taskOrder
        .map((id) => tasksById[id])
        .filter((task): task is TrackedTask => task !== undefined && task.templateId === templateId),
    [taskOrder, tasksById, templateId],
  );

  const objectUrlsRef = useRef<Set<string>>(new Set());

  useEffect(() => {
    const urls = objectUrlsRef.current;
    return () => {
      urls.forEach((url) => URL.revokeObjectURL(url));
      urls.clear();
    };
  }, []);

  useEffect(() => {
    const controller = new AbortController();
    setStatus("loading");
    setErrorMessage("");
    setSubmitError("");
    setSubmitNotice("");

    apiFetch<TemplateDetail>(`/api/templates/${encodeURIComponent(templateId)}`, {
      signal: controller.signal,
    })
      .then((detail) => {
        setTemplate(detail);
        setSlots(createIdleSlots(detail.requiredImageCount));
        setStatus("success");
      })
      .catch((error: unknown) => {
        if (error instanceof DOMException && error.name === "AbortError") {
          return;
        }
        setTemplate(null);
        if (isApiError(error) && error.code === "TEMPLATE_NOT_FOUND") {
          setStatus("notFound");
          return;
        }
        setErrorMessage(isApiError(error) ? error.message : "模板加载失败，请稍后重试");
        setStatus("error");
      });

    return () => controller.abort();
  }, [templateId, reloadKey]);

  const releaseObjectUrl = (url: string | null) => {
    if (!url) {
      return;
    }
    URL.revokeObjectURL(url);
    objectUrlsRef.current.delete(url);
  };

  const startUpload = async (index: number, file: File) => {
    if (!template) {
      return;
    }
    const objectUrl = URL.createObjectURL(file);
    objectUrlsRef.current.add(objectUrl);
    setSlots((prev) =>
      replaceSlot(prev, index, {
        status: "uploading",
        previewUrl: objectUrl,
        objectUrl,
        file,
        fileName: file.name,
        assetId: null,
        errorMessage: null,
      }),
    );

    const formData = new FormData();
    formData.append("file", file);
    formData.append("templateId", template.id);

    try {
      const uploaded = await apiFetch<AssetUploadResponse>("/api/assets", {
        method: "POST",
        body: formData,
      });
      // 上传成功后以服务端 url 为准，本地预览地址立即释放
      releaseObjectUrl(objectUrl);
      setSlots((prev) =>
        replaceSlot(prev, index, {
          status: "uploaded",
          previewUrl: uploaded.url,
          objectUrl: null,
          file,
          fileName: file.name,
          assetId: uploaded.assetId,
          errorMessage: null,
        }),
      );
    } catch (error) {
      releaseObjectUrl(objectUrl);
      setSlots((prev) =>
        replaceSlot(prev, index, {
          status: "failed",
          previewUrl: null,
          objectUrl: null,
          file,
          fileName: file.name,
          assetId: null,
          errorMessage: mapUploadError(error, template.maxFileSizeBytes),
        }),
      );
    }
  };

  const validateFile = (file: File): string | null => {
    if (!template) {
      return "模板信息缺失，请刷新页面";
    }
    if (!template.acceptedMimeTypes.includes(file.type)) {
      return "仅支持 JPG/PNG 图片";
    }
    if (file.size === 0) {
      return "图片内容为空，请重新选择";
    }
    if (file.size > template.maxFileSizeBytes) {
      return `图片超过 ${formatMegabytes(template.maxFileSizeBytes)}`;
    }
    return null;
  };

  const handleSelect = (index: number, file: File) => {
    if (!template || submitting) {
      return;
    }
    releaseObjectUrl(slots[index]?.objectUrl ?? null);

    const validationMessage = validateFile(file);
    if (validationMessage) {
      setSlots((prev) =>
        replaceSlot(prev, index, {
          ...createIdleUploadSlot(),
          status: "failed",
          fileName: file.name,
          errorMessage: validationMessage,
        }),
      );
      return;
    }
    void startUpload(index, file);
  };

  const handleRetry = (index: number) => {
    const file = slots[index]?.file;
    if (file) {
      void startUpload(index, file);
    }
  };

  const handleRemove = (index: number) => {
    if (submitting) {
      return;
    }
    releaseObjectUrl(slots[index]?.objectUrl ?? null);
    setSlots((prev) => replaceSlot(prev, index, createIdleUploadSlot()));
  };

  const uploadedCount = slots.filter((slot) => slot.status === "uploaded").length;
  const missingCount = Math.max((template?.requiredImageCount ?? 0) - uploadedCount, 0);
  const allUploaded = slots.length > 0 && slots.every((slot) => slot.status === "uploaded");
  const canSubmit = Boolean(template) && allUploaded && !submitting;

  const handleSubmit = async () => {
    if (!template || !canSubmit) {
      return;
    }
    setSubmitting(true);
    setSubmitError("");
    setSubmitNotice("");

    const assetIds = slots
      .map((slot) => slot.assetId)
      .filter((assetId): assetId is string => assetId !== null);

    try {
      const accepted = await apiFetch<TaskAccepted>("/api/tasks", {
        method: "POST",
        body: JSON.stringify({ templateId: template.id, assetIds }),
      });
      setSubmitting(false);
      upsertTask({
        id: accepted.taskId,
        templateId: template.id,
        templateTitle: template.title,
        templateCoverUrl: template.coverUrl,
        status: accepted.status,
        currentStage: accepted.currentStage,
        failureStage: null,
        failureReason: null,
        resultUrl: null,
        createdAt: accepted.createdAt,
      });
      slots.forEach((slot) => releaseObjectUrl(slot.objectUrl));
      setSlots(createIdleSlots(template.requiredImageCount));
      setSubmitNotice("制作任务已受理，可在右侧查看");
    } catch (error) {
      setSubmitError(mapSubmitError(error));
    } finally {
      setSubmitting(false);
    }
  };

  if (status === "loading") {
    return <DetailSkeleton />;
  }

  if (status === "notFound") {
    return (
      <section className="mx-auto max-w-3xl py-6">
        <Link href="/" className="text-sm text-muted transition-colors hover:text-ink">
          ← 返回模板列表
        </Link>
        <div className="mt-6">
          <EmptyState
            title="模板不存在"
            description="该模板可能已下线，或链接有误。"
            action={
              <Link
                href="/"
                className="inline-flex h-9 items-center rounded-xl border border-line bg-surface px-3.5 text-xs font-medium text-ink transition-colors hover:bg-surface-hover"
              >
                返回模板列表
              </Link>
            }
          />
        </div>
      </section>
    );
  }

  if (status === "error" || !template) {
    return (
      <section className="mx-auto max-w-3xl py-6">
        <Link href="/" className="text-sm text-muted transition-colors hover:text-ink">
          ← 返回模板列表
        </Link>
        <div className="mt-6">
          <ErrorState message={errorMessage} onRetry={() => setReloadKey((key) => key + 1)} />
        </div>
      </section>
    );
  }

  const acceptedMimeTypes = template.acceptedMimeTypes.join(",");
  const acceptedLabels =
    template.acceptedMimeTypes.map((mimeType) => MIME_LABELS[mimeType] ?? mimeType).join("/") || "JPG/PNG";

  return (
    <section className="grid gap-6 lg:grid-cols-[minmax(0,1fr)_380px] lg:items-start">
      <div>
        <Link href="/" className="text-sm text-muted transition-colors hover:text-ink">
          ← 返回模板列表
        </Link>

        <h1 className="mt-4 text-2xl font-semibold text-ink">{template.title}</h1>

        <div className="relative mt-4 aspect-[4/3] w-full overflow-hidden rounded-card border border-line bg-surface-hover">
          <Image
            src={template.coverUrl}
            alt={`${template.title}模板封面`}
            fill
            priority
            sizes="(max-width: 1024px) 100vw, 60vw"
            className="object-cover"
          />
        </div>

        <p className="mt-4 text-sm leading-6 text-muted">{template.description}</p>
        <p className="mt-3 text-xs text-muted">
          素材要求：需要 {template.requiredImageCount} 张 · 支持 {acceptedLabels} · 单张 ≤{" "}
          {formatMegabytes(template.maxFileSizeBytes)}
        </p>

        <div className="mt-8 rounded-card border border-line bg-surface p-5">
          <div className="flex items-baseline justify-between gap-3">
            <h2 className="text-base font-medium text-ink">上传素材</h2>
            <span className="text-xs text-muted">
              {uploadedCount} / {template.requiredImageCount}
            </span>
          </div>

          <div className="mt-4 grid grid-cols-2 gap-3 sm:grid-cols-3">
            {slots.map((slot, index) => (
              <UploadSlot
                key={index}
                index={index}
                slot={slot}
                accept={acceptedMimeTypes}
                disabled={submitting}
                onSelect={(file) => handleSelect(index, file)}
                onRetry={() => handleRetry(index)}
                onRemove={() => handleRemove(index)}
              />
            ))}
          </div>

          <Button className="mt-5 w-full" onClick={() => void handleSubmit()} disabled={!canSubmit}>
            {submitting ? "提交中…" : "立即制作"}
          </Button>

          {submitError ? (
            <p role="alert" className="mt-3 text-center text-xs text-danger">
              {submitError}
            </p>
          ) : null}
          <p className="mt-2 text-center text-xs text-muted">
            {submitting
              ? "正在提交制作任务…"
              : allUploaded
                ? "素材已就绪，点击立即制作"
                : `还需上传 ${missingCount} 张素材`}
          </p>
        </div>
      </div>

      <aside className="rounded-card border border-line bg-surface p-5 lg:sticky lg:top-24">
        <div className="flex items-baseline justify-between gap-3">
          <h2 className="text-base font-medium text-ink">我的制作</h2>
          <span className="text-xs text-muted">{templateTasks.length} 个任务</span>
        </div>
        <p className="mt-1.5 text-xs leading-5 text-muted">
          该模板相关的任务会在此处自动刷新进度。
        </p>

        {submitNotice ? (
          <p role="status" className="mt-3 rounded-lg bg-brand/10 px-3 py-2 text-xs text-brand">
            {submitNotice}
          </p>
        ) : null}

        <div className="mt-4 flex flex-col gap-3">
          {templateTasks.length === 0 ? (
            <p className="rounded-xl border border-dashed border-line px-4 py-8 text-center text-xs text-muted">
              提交制作后，任务会出现在这里
            </p>
          ) : (
            templateTasks.map((task) => <TaskCard key={task.id} task={task} />)
          )}
        </div>
      </aside>
    </section>
  );
}
