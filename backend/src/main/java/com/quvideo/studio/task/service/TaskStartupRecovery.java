package com.quvideo.studio.task.service;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.stereotype.Component;

/**
 * 服务重启不恢复未完成任务：启动时把残留的 QUEUED / PROCESSING 统一置为失败。
 */
@Component
public class TaskStartupRecovery implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(TaskStartupRecovery.class);
    private static final String INTERRUPTED_REASON = "服务重启导致任务中断";

    private final TaskStateService taskStateService;

    public TaskStartupRecovery(TaskStateService taskStateService) {
        this.taskStateService = taskStateService;
    }

    @Override
    public void run(ApplicationArguments args) {
        int count = taskStateService.failInterruptedTasks(INTERRUPTED_REASON);
        if (count > 0) {
            log.warn("服务重启：{} 个未完成任务已置为失败", count);
        }
    }
}
