package com.quvideo.studio.task.service;

import com.quvideo.studio.task.mapper.CreationTaskMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * 任务状态写入：全部为条件更新，终态任务不会被后续写入改写。
 */
@Service
public class TaskStateService {

    private static final Logger log = LoggerFactory.getLogger(TaskStateService.class);
    private static final int FAILURE_REASON_MAX_LENGTH = 500;

    private final CreationTaskMapper creationTaskMapper;

    public TaskStateService(CreationTaskMapper creationTaskMapper) {
        this.creationTaskMapper = creationTaskMapper;
    }

    @Transactional
    public boolean markStage(String taskId, String stage) {
        int updated = creationTaskMapper.updateStage(taskId, stage);
        if (updated == 0) {
            log.warn("任务不处于可推进状态，放弃阶段写入：taskId={}, stage={}", taskId, stage);
            return false;
        }
        return true;
    }

    @Transactional
    public boolean markSucceeded(String taskId, String resultUrl) {
        int updated = creationTaskMapper.updateSucceeded(taskId, resultUrl);
        if (updated == 0) {
            log.warn("任务已终结，放弃成功状态写入：taskId={}", taskId);
            return false;
        }
        return true;
    }

    @Transactional
    public boolean markFailed(String taskId, String stage, String reason) {
        int updated = creationTaskMapper.updateFailed(taskId, stage, truncate(reason));
        if (updated == 0) {
            log.warn("任务已终结，放弃失败状态写入：taskId={}, stage={}", taskId, stage);
            return false;
        }
        return true;
    }

    @Transactional
    public int failInterruptedTasks(String reason) {
        return creationTaskMapper.failInterruptedTasks(truncate(reason));
    }

    private String truncate(String reason) {
        if (reason == null) {
            return null;
        }
        return reason.length() <= FAILURE_REASON_MAX_LENGTH
                ? reason
                : reason.substring(0, FAILURE_REASON_MAX_LENGTH);
    }
}
