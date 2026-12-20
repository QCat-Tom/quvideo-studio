package com.quvideo.studio.task;

/**
 * 任务状态与阶段枚举，与 docs/contract.md 第 4 节一致。
 */
public final class TaskStage {

    public static final String CHECK = "CHECK";
    public static final String GENERATE = "GENERATE";
    public static final String FINALIZE = "FINALIZE";
    public static final String FINISHED = "FINISHED";

    public static final String STATUS_QUEUED = "QUEUED";

    private TaskStage() {
    }

    public static String displayName(String stage) {
        return switch (stage) {
            case CHECK -> "素材检查";
            case GENERATE -> "模拟生成";
            case FINALIZE -> "结果整理";
            default -> stage;
        };
    }
}
