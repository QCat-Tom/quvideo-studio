package com.quvideo.studio.task.service;

import com.quvideo.studio.config.StudioProperties;
import com.quvideo.studio.simulation.SimulationSettings;
import com.quvideo.studio.task.TaskStage;
import com.quvideo.studio.task.entity.TaskAssetFileView;
import com.quvideo.studio.task.mapper.CreationTaskMapper;
import com.quvideo.studio.task.mapper.TaskAssetMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.List;
import java.util.function.Supplier;

/**
 * 异步执行「素材检查 → 模拟生成 → 结果整理」三阶段。
 * 每次阶段写入都由独立事务提交，外部轮询能观察到独立边界。
 */
@Service
public class TaskExecutionService {

    private static final Logger log = LoggerFactory.getLogger(TaskExecutionService.class);
    private static final String DEMO_PREFIX = "/demo/";

    private final CreationTaskMapper creationTaskMapper;
    private final TaskAssetMapper taskAssetMapper;
    private final TaskStateService taskStateService;
    private final StudioProperties studioProperties;

    public TaskExecutionService(CreationTaskMapper creationTaskMapper, TaskAssetMapper taskAssetMapper,
                                TaskStateService taskStateService, StudioProperties studioProperties) {
        this.creationTaskMapper = creationTaskMapper;
        this.taskAssetMapper = taskAssetMapper;
        this.taskStateService = taskStateService;
        this.studioProperties = studioProperties;
    }

    public void execute(String taskId, SimulationSettings settings) {
        String currentStage = TaskStage.CHECK;
        try {
            runStage(taskId, TaskStage.CHECK, settings, () -> {
                checkAssets(taskId);
                return null;
            });

            currentStage = TaskStage.GENERATE;
            runStage(taskId, TaskStage.GENERATE, settings, () -> {
                // 不调用真实 AI，仅记录模拟生成完成
                log.info("模拟生成完成：taskId={}", taskId);
                return null;
            });

            currentStage = TaskStage.FINALIZE;
            String resultUrl = runStage(taskId, TaskStage.FINALIZE, settings, () -> finalizeResult(taskId));

            taskStateService.markSucceeded(taskId, resultUrl);
        } catch (TaskAbortedException ex) {
            log.info("任务已不处于可执行状态，停止后续阶段：taskId={}, stage={}", taskId, currentStage);
        } catch (StageFailureException ex) {
            log.error("任务执行失败：taskId={}, stage={}, reason={}", taskId, ex.getStage(), ex.getReason(), ex);
            taskStateService.markFailed(taskId, ex.getStage(), ex.getReason());
        } catch (RuntimeException ex) {
            log.error("任务执行异常：taskId={}, stage={}", taskId, currentStage, ex);
            taskStateService.markFailed(taskId, currentStage, "任务执行异常，请稍后重试");
        }
    }

    private String runStage(String taskId, String stage, SimulationSettings settings, Supplier<String> work) {
        if (!taskStateService.markStage(taskId, stage)) {
            throw new TaskAbortedException();
        }
        sleepForStage(stage, settings.delayFor(stage));
        if (settings.shouldFailAt(stage)) {
            throw new StageFailureException(stage, resolveFailReason(stage, settings));
        }
        try {
            return work.get();
        } catch (StageFailureException ex) {
            throw ex;
        } catch (RuntimeException ex) {
            log.error("阶段执行异常：taskId={}, stage={}", taskId, stage, ex);
            throw new StageFailureException(stage, TaskStage.displayName(stage) + "阶段执行异常");
        }
    }

    private void sleepForStage(String stage, long delayMs) {
        if (delayMs <= 0) {
            return;
        }
        try {
            Thread.sleep(delayMs);
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
            throw new StageFailureException(stage, "任务执行被中断");
        }
    }

    private void checkAssets(String taskId) {
        List<TaskAssetFileView> assets = taskAssetMapper.selectFileViewsByTaskId(taskId);
        if (assets.isEmpty()) {
            throw new StageFailureException(TaskStage.CHECK, "任务未关联任何素材");
        }
        Path storageRoot = resolveStorageRoot();
        for (TaskAssetFileView asset : assets) {
            Path file = storageRoot.resolve(asset.getStoredPath()).normalize();
            try {
                if (!file.startsWith(storageRoot) || !Files.isRegularFile(file) || Files.size(file) == 0) {
                    throw new StageFailureException(TaskStage.CHECK, "素材文件缺失或为空：" + asset.getAssetId());
                }
            } catch (IOException ex) {
                throw new StageFailureException(TaskStage.CHECK, "素材文件读取失败：" + asset.getAssetId());
            }
        }
    }

    private String finalizeResult(String taskId) {
        String coverUrl = creationTaskMapper.selectTemplateCoverUrl(taskId);
        if (coverUrl == null || !coverUrl.startsWith(DEMO_PREFIX)) {
            throw new StageFailureException(TaskStage.FINALIZE, "模板封面地址不可用，无法生成结果");
        }
        Path assetsRoot = Paths.get(studioProperties.getAssetsRoot()).toAbsolutePath().normalize();
        Path source = assetsRoot.resolve(coverUrl.substring(DEMO_PREFIX.length())).normalize();
        if (!source.startsWith(assetsRoot) || !Files.isRegularFile(source)) {
            throw new StageFailureException(TaskStage.FINALIZE, "模板封面文件缺失，无法生成结果");
        }

        Path target = resolveStorageRoot().resolve("results").resolve(taskId + ".png").normalize();
        try {
            Files.createDirectories(target.getParent());
            Files.copy(source, target, StandardCopyOption.REPLACE_EXISTING);
        } catch (IOException ex) {
            log.error("结果文件写入失败：taskId={}, target={}", taskId, target, ex);
            throw new StageFailureException(TaskStage.FINALIZE, "结果文件写入失败");
        }
        return "/results/" + taskId + ".png";
    }

    private String resolveFailReason(String stage, SimulationSettings settings) {
        String failReason = settings.failReason();
        if (failReason != null && !failReason.isBlank()) {
            return failReason;
        }
        return "模拟" + TaskStage.displayName(stage) + "失败";
    }

    private Path resolveStorageRoot() {
        return Paths.get(studioProperties.getStorageRoot()).toAbsolutePath().normalize();
    }

    /** 任务已终结（例如被重启降级置为失败），停止后续阶段 */
    private static class TaskAbortedException extends RuntimeException {
    }

    static class StageFailureException extends RuntimeException {

        private final String stage;
        private final String reason;

        StageFailureException(String stage, String reason) {
            super(reason);
            this.stage = stage;
            this.reason = reason;
        }

        String getStage() {
            return stage;
        }

        String getReason() {
            return reason;
        }
    }
}
