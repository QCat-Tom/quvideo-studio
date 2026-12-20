import type { TaskStatus } from "@/lib/types";

const STATUS_CONFIG: Record<TaskStatus, { label: string; className: string }> = {
  QUEUED: { label: "等待处理", className: "bg-white/10 text-muted" },
  PROCESSING: { label: "处理中", className: "bg-warning/15 text-warning" },
  SUCCEEDED: { label: "已完成", className: "bg-brand/15 text-brand" },
  FAILED: { label: "失败", className: "bg-danger/15 text-danger" },
};

interface StatusBadgeProps {
  status: TaskStatus;
  className?: string;
}

export function StatusBadge({ status, className = "" }: StatusBadgeProps) {
  const config = STATUS_CONFIG[status];
  return (
    <span
      className={`inline-flex items-center rounded-full px-2.5 py-1 text-xs font-medium ${config.className} ${className}`}
    >
      {config.label}
    </span>
  );
}
