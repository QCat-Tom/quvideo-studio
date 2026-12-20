import { Button } from "@/components/Button";

interface ErrorStateProps {
  title?: string;
  message: string;
  onRetry: () => void;
  retrying?: boolean;
}

export function ErrorState({ title = "加载失败", message, onRetry, retrying = false }: ErrorStateProps) {
  return (
    <div
      role="alert"
      className="flex flex-col items-center justify-center rounded-card border border-line bg-surface px-6 py-16 text-center"
    >
      <span
        aria-hidden="true"
        className="mb-4 grid h-12 w-12 place-items-center rounded-full bg-danger/15 text-danger"
      >
        <svg viewBox="0 0 24 24" fill="none" stroke="currentColor" strokeWidth="1.6" className="h-6 w-6">
          <circle cx="12" cy="12" r="9" />
          <path d="M12 7.5v5.5" strokeLinecap="round" />
          <circle cx="12" cy="16.5" r="0.9" fill="currentColor" stroke="none" />
        </svg>
      </span>
      <p className="text-sm font-medium text-ink">{title}</p>
      <p className="mt-1.5 max-w-md text-xs text-muted">{message}</p>
      <Button variant="secondary" size="sm" className="mt-5" onClick={onRetry} disabled={retrying}>
        {retrying ? "正在重新加载…" : "重新加载"}
      </Button>
    </div>
  );
}
