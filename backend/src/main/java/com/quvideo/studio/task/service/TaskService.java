package com.quvideo.studio.task.service;

import com.quvideo.studio.asset.entity.UploadedAssetEntity;
import com.quvideo.studio.asset.mapper.UploadedAssetMapper;
import com.quvideo.studio.common.BusinessException;
import com.quvideo.studio.config.TaskExecutorConfig;
import com.quvideo.studio.simulation.service.SimulationService;
import com.quvideo.studio.simulation.SimulationSettings;
import com.quvideo.studio.task.TaskStage;
import com.quvideo.studio.task.dto.CreateTaskRequest;
import com.quvideo.studio.task.dto.CreateTaskResponse;
import com.quvideo.studio.task.dto.TaskDetailResponse;
import com.quvideo.studio.task.dto.TaskListResponse;
import com.quvideo.studio.task.dto.TaskSummaryResponse;
import com.quvideo.studio.task.entity.CreationTaskEntity;
import com.quvideo.studio.task.entity.CreationTaskView;
import com.quvideo.studio.task.mapper.CreationTaskMapper;
import com.quvideo.studio.template.entity.TemplateEntity;
import com.quvideo.studio.template.mapper.TemplateMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpStatus;
import org.springframework.scheduling.concurrent.ThreadPoolTaskExecutor;
import org.springframework.stereotype.Service;

import java.time.LocalDateTime;
import java.time.temporal.ChronoUnit;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.UUID;

@Service
public class TaskService {

    private static final Logger log = LoggerFactory.getLogger(TaskService.class);

    private final TemplateMapper templateMapper;
    private final UploadedAssetMapper uploadedAssetMapper;
    private final CreationTaskMapper creationTaskMapper;
    private final TaskAcceptanceService taskAcceptanceService;
    private final TaskStateService taskStateService;
    private final TaskExecutionService taskExecutionService;
    private final SimulationService simulationService;
    private final ThreadPoolTaskExecutor taskWorkerExecutor;

    public TaskService(TemplateMapper templateMapper, UploadedAssetMapper uploadedAssetMapper,
                       CreationTaskMapper creationTaskMapper, TaskAcceptanceService taskAcceptanceService,
                       TaskStateService taskStateService, TaskExecutionService taskExecutionService,
                       SimulationService simulationService,
                       @Qualifier(TaskExecutorConfig.TASK_WORKER_EXECUTOR) ThreadPoolTaskExecutor taskWorkerExecutor) {
        this.templateMapper = templateMapper;
        this.uploadedAssetMapper = uploadedAssetMapper;
        this.creationTaskMapper = creationTaskMapper;
        this.taskAcceptanceService = taskAcceptanceService;
        this.taskStateService = taskStateService;
        this.taskExecutionService = taskExecutionService;
        this.simulationService = simulationService;
        this.taskWorkerExecutor = taskWorkerExecutor;
    }

    public CreateTaskResponse createTask(Long userId, CreateTaskRequest request) {
        TemplateEntity template = templateMapper.selectEnabledById(request.getTemplateId());
        if (template == null) {
            throw new BusinessException("TEMPLATE_NOT_FOUND", HttpStatus.NOT_FOUND, "模板不存在或已禁用");
        }

        List<String> assetIds = normalizeAssetIds(request.getAssetIds());
        if (assetIds.size() != template.getRequiredImageCount()) {
            throw new BusinessException("ASSET_COUNT_MISMATCH", HttpStatus.BAD_REQUEST,
                    "素材数量与模板要求不符，需要 " + template.getRequiredImageCount() + " 张");
        }
        validateAssetOwnership(userId, template.getId(), assetIds);

        String taskId = UUID.randomUUID().toString();
        LocalDateTime createdAt = LocalDateTime.now().truncatedTo(ChronoUnit.MILLIS);
        CreationTaskEntity task = new CreationTaskEntity();
        task.setId(taskId);
        task.setUserId(userId);
        task.setTemplateId(template.getId());
        task.setStatus(TaskStage.STATUS_QUEUED);
        task.setCurrentStage(null);
        task.setCreatedAt(createdAt);
        task.setUpdatedAt(createdAt);
        taskAcceptanceService.persist(task, assetIds);

        submitToExecutor(taskId);
        return new CreateTaskResponse(taskId, TaskStage.STATUS_QUEUED, null, createdAt);
    }

    public TaskDetailResponse getTask(Long userId, String taskId) {
        CreationTaskView view = creationTaskMapper.selectViewByIdAndUserId(taskId, userId);
        if (view == null) {
            throw new BusinessException("TASK_NOT_FOUND", HttpStatus.NOT_FOUND, "任务不存在或无权访问");
        }
        return TaskDetailResponse.from(view);
    }

    public TaskListResponse listTasks(Long userId) {
        List<TaskSummaryResponse> items = creationTaskMapper.selectViewsByUserId(userId).stream()
                .map(TaskSummaryResponse::from)
                .toList();
        return new TaskListResponse(items);
    }

    private void submitToExecutor(String taskId) {
        // 受理时捕获配置快照，之后的模拟配置修改不影响本任务
        SimulationSettings settings = simulationService.snapshot();
        try {
            taskWorkerExecutor.execute(() -> taskExecutionService.execute(taskId, settings));
        } catch (RuntimeException ex) {
            log.error("任务调度失败：taskId={}", taskId, ex);
            taskStateService.markFailed(taskId, TaskStage.CHECK, "任务调度失败");
        }
    }

    private List<String> normalizeAssetIds(List<String> rawAssetIds) {
        if (rawAssetIds == null || rawAssetIds.isEmpty()) {
            throw new BusinessException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST, "素材列表不能为空");
        }
        LinkedHashSet<String> distinct = new LinkedHashSet<>();
        for (String rawAssetId : rawAssetIds) {
            String assetId = rawAssetId == null ? "" : rawAssetId.trim();
            if (assetId.isEmpty()) {
                throw new BusinessException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST, "素材 ID 不能为空");
            }
            distinct.add(assetId);
        }
        return new ArrayList<>(distinct);
    }

    private void validateAssetOwnership(Long userId, String templateId, List<String> assetIds) {
        for (String assetId : assetIds) {
            UploadedAssetEntity asset = uploadedAssetMapper.selectByIdAndUserId(assetId, userId);
            if (asset == null || !templateId.equals(asset.getTemplateId())) {
                throw new BusinessException("ASSET_INVALID", HttpStatus.BAD_REQUEST,
                        "素材不存在、不属于当前用户或不属于该模板");
            }
        }
    }
}
