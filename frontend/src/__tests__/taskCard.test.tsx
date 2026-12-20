import { render, screen } from "@testing-library/react";
import { beforeEach, describe, expect, it, vi } from "vitest";
import { TaskCard } from "@/components/TaskCard";
import { TASK_QUERY_ERROR_MESSAGE } from "@/hooks/useTaskPolling";
import { useTaskStore } from "@/stores/taskStore";
import { makeTaskSummary } from "@/test/fixtures";

vi.mock("next/image", () => ({
  // eslint-disable-next-line @next/next/no-img-element -- 测试中用原生 img 替代 next/image
  default: ({ src, alt }: { src: string; alt: string }) => <img src={src} alt={alt} />,
}));

vi.mock("@/hooks/useTaskPolling", async (importOriginal) => {
  const actual = await importOriginal<typeof import("@/hooks/useTaskPolling")>();
  return { ...actual, refreshTask: vi.fn() };
});

describe("TaskCard", () => {
  beforeEach(() => {
    useTaskStore.getState().clearAll();
  });

  it("失败任务展示失败阶段与原因", () => {
    render(
      <TaskCard
        task={makeTaskSummary({
          id: "task-failed",
          status: "FAILED",
          currentStage: "GENERATE",
          failureStage: "GENERATE",
          failureReason: "模拟生成服务超时",
        })}
      />,
    );

    expect(screen.getByText("失败")).toBeInTheDocument();
    expect(screen.getByText(/模拟生成失败/)).toBeInTheDocument();
    expect(screen.getByText(/模拟生成服务超时/)).toBeInTheDocument();
  });

  it("成功任务展示可预览的结果地址", () => {
    render(
      <TaskCard
        task={makeTaskSummary({
          id: "task-ok",
          status: "SUCCEEDED",
          currentStage: "FINISHED",
          resultUrl: "/results/task-ok.png",
        })}
      />,
    );

    expect(screen.getByText("已完成")).toBeInTheDocument();
    expect(screen.getByRole("link", { name: /查看结果/ })).toHaveAttribute("href", "/results/task-ok.png");
  });

  it("查询异常以警告形式展示，任务状态保持不变", () => {
    useTaskStore.getState().upsertTask(makeTaskSummary({ id: "task-queued" }));
    useTaskStore.getState().setQueryError("task-queued", TASK_QUERY_ERROR_MESSAGE);

    render(<TaskCard task={makeTaskSummary({ id: "task-queued" })} />);

    expect(screen.getAllByText("等待处理").length).toBeGreaterThan(0);
    expect(screen.getByText("已受理，正在等待处理")).toBeInTheDocument();
    expect(screen.getByText(TASK_QUERY_ERROR_MESSAGE)).toBeInTheDocument();
    expect(screen.getByRole("button", { name: "立即刷新" })).toBeInTheDocument();
    expect(useTaskStore.getState().tasksById["task-queued"].status).toBe("QUEUED");
  });
});
