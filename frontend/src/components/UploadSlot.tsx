"use client";

import { useRef, type ChangeEvent } from "react";

export type UploadSlotStatus = "idle" | "uploading" | "uploaded" | "failed";

export interface UploadSlotState {
  status: UploadSlotStatus;
  previewUrl: string | null;
  /** 本地预览的 object URL；上传结束或槽位清空后必须 revoke */
  objectUrl: string | null;
  /** 保留待重试的文件；本地校验失败时为 null，重试则重新选择 */
  file: File | null;
  fileName: string | null;
  assetId: string | null;
  errorMessage: string | null;
}

export function createIdleUploadSlot(): UploadSlotState {
  return {
    status: "idle",
    previewUrl: null,
    objectUrl: null,
    file: null,
    fileName: null,
    assetId: null,
    errorMessage: null,
  };
}

interface UploadSlotProps {
  index: number;
  slot: UploadSlotState;
  accept: string;
  disabled?: boolean;
  onSelect: (file: File) => void;
  onRetry: () => void;
  onRemove: () => void;
}

const labelClass =
  "inline-flex items-center gap-1 rounded-md border border-white/20 bg-black/30 px-2 py-1 text-[11px] text-white transition-colors hover:bg-black/50 has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-brand";

export function UploadSlot({ index, slot, accept, disabled = false, onSelect, onRetry, onRemove }: UploadSlotProps) {
  const pickerRef = useRef<HTMLInputElement>(null);
  const retryPickerRef = useRef<HTMLInputElement>(null);
  const slotNumber = index + 1;

  const handleChange = (event: ChangeEvent<HTMLInputElement>) => {
    const file = event.target.files?.[0];
    // 清空 value，保证同一文件再次选择也能触发 change
    event.target.value = "";
    if (file) {
      onSelect(file);
    }
  };

  const handleRetry = () => {
    if (slot.file) {
      onRetry();
      return;
    }
    retryPickerRef.current?.click();
  };

  if (slot.status === "idle") {
    return (
      <label className="flex aspect-[4/3] cursor-pointer flex-col items-center justify-center gap-2 rounded-xl border border-dashed border-line bg-canvas px-2 text-center text-xs text-muted transition-colors hover:border-brand/60 hover:text-ink has-[:focus-visible]:outline-2 has-[:focus-visible]:outline-offset-2 has-[:focus-visible]:outline-brand">
        <input
          ref={pickerRef}
          type="file"
          accept={accept}
          aria-label={`上传第 ${slotNumber} 张素材`}
          className="sr-only"
          disabled={disabled}
          onChange={handleChange}
        />
        <svg
          aria-hidden="true"
          viewBox="0 0 24 24"
          fill="none"
          stroke="currentColor"
          strokeWidth="1.6"
          className="h-6 w-6"
        >
          <path d="M12 16V5m0 0L8 9m4-4 4 4" strokeLinecap="round" strokeLinejoin="round" />
          <path d="M4 15v2.5A2.5 2.5 0 0 0 6.5 20h11a2.5 2.5 0 0 0 2.5-2.5V15" strokeLinecap="round" />
        </svg>
        <span>点击上传</span>
        <span className="text-[11px]">第 {slotNumber} 张</span>
      </label>
    );
  }

  if (slot.status === "uploading") {
    return (
      <div className="relative aspect-[4/3] overflow-hidden rounded-xl border border-line bg-surface-hover">
        {slot.previewUrl ? (
          // eslint-disable-next-line @next/next/no-img-element -- 本地 object URL 无法经 next/image 优化
          <img
            src={slot.previewUrl}
            alt={`第 ${slotNumber} 张素材上传预览`}
            className="absolute inset-0 h-full w-full object-cover opacity-60"
          />
        ) : null}
        <div
          role="status"
          className="absolute inset-0 flex flex-col items-center justify-center gap-2 bg-black/55 text-[11px] text-white"
        >
          <span
            aria-hidden="true"
            className="h-5 w-5 animate-spin rounded-full border-2 border-white/30 border-t-white"
          />
          上传中…
        </div>
      </div>
    );
  }

  if (slot.status === "failed") {
    return (
      <div className="flex aspect-[4/3] flex-col items-center justify-center gap-2 rounded-xl border border-dashed border-danger/50 bg-danger/5 px-3 text-center">
        <p role="alert" className="text-[11px] leading-4 text-danger">
          {slot.errorMessage ?? "上传失败，请重试"}
        </p>
        <button
          type="button"
          onClick={handleRetry}
          disabled={disabled}
          aria-label={`重试第 ${slotNumber} 张素材`}
          className="rounded-md border border-line px-2.5 py-1 text-[11px] text-ink transition-colors hover:bg-surface-hover disabled:cursor-not-allowed disabled:opacity-50"
        >
          重试
        </button>
        <input
          ref={retryPickerRef}
          type="file"
          accept={accept}
          aria-label={`重新选择第 ${slotNumber} 张素材`}
          className="sr-only"
          disabled={disabled}
          onChange={handleChange}
        />
      </div>
    );
  }

  return (
    <div className="relative aspect-[4/3] overflow-hidden rounded-xl border border-line bg-surface-hover">
      {slot.previewUrl ? (
        // eslint-disable-next-line @next/next/no-img-element -- 服务端素材地址带鉴权 Cookie，无需 next/image 优化
        <img
          src={slot.previewUrl}
          alt={`第 ${slotNumber} 张素材预览`}
          className="absolute inset-0 h-full w-full object-cover"
        />
      ) : null}
      <div className="absolute inset-x-0 bottom-0 flex items-center justify-between gap-2 bg-black/65 px-2 py-1.5 backdrop-blur-sm">
        <label className={labelClass}>
          替换
          <input
            type="file"
            accept={accept}
            aria-label={`替换第 ${slotNumber} 张素材`}
            className="sr-only"
            disabled={disabled}
            onChange={handleChange}
          />
        </label>
        <button
          type="button"
          onClick={onRemove}
          disabled={disabled}
          aria-label={`移除第 ${slotNumber} 张素材`}
          className="rounded-md border border-white/20 bg-black/30 px-2 py-1 text-[11px] text-white transition-colors hover:bg-black/50 disabled:cursor-not-allowed disabled:opacity-50"
        >
          移除
        </button>
      </div>
    </div>
  );
}
