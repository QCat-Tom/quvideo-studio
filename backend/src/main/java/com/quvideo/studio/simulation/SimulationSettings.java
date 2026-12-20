package com.quvideo.studio.simulation;

import com.quvideo.studio.task.TaskStage;

/**
 * 任务创建时捕获的模拟配置快照，保证修改只影响之后新创建的任务。
 */
public record SimulationSettings(long checkDelayMs, long generateDelayMs, long finalizeDelayMs,
                                 String failStage, String failReason) {

    public long delayFor(String stage) {
        return switch (stage) {
            case TaskStage.CHECK -> checkDelayMs;
            case TaskStage.GENERATE -> generateDelayMs;
            case TaskStage.FINALIZE -> finalizeDelayMs;
            default -> 0L;
        };
    }

    public boolean shouldFailAt(String stage) {
        return stage.equals(failStage);
    }
}
