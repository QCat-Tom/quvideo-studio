package com.quvideo.studio.simulation.service;

import com.quvideo.studio.common.BusinessException;
import com.quvideo.studio.simulation.SimulationProperties;
import com.quvideo.studio.simulation.SimulationSettings;
import com.quvideo.studio.simulation.dto.SimulationResponse;
import com.quvideo.studio.simulation.dto.SimulationUpdateRequest;
import com.quvideo.studio.task.TaskStage;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;

/**
 * 单实例内存配置：修改立即生效于之后创建的任务，服务重启恢复 application.yml 中的默认值。
 */
@Service
public class SimulationService {

    private static final Set<String> SUPPORTED_STAGES = Set.of(TaskStage.CHECK, TaskStage.GENERATE, TaskStage.FINALIZE);
    private static final long MAX_DELAY_MS = 600_000L;

    private final SimulationProperties properties;
    private volatile SimulationSettings current;

    public SimulationService(SimulationProperties properties) {
        this.properties = properties;
        this.current = new SimulationSettings(
                properties.getDelays().getCheck(),
                properties.getDelays().getGenerate(),
                properties.getDelays().getFinalize(),
                null,
                null);
    }

    /** 任务受理时取快照，保证后续修改不影响已受理任务 */
    public SimulationSettings snapshot() {
        return current;
    }

    public SimulationResponse getSettings() {
        return toResponse(current);
    }

    public synchronized SimulationResponse update(SimulationUpdateRequest request) {
        SimulationSettings base = current;

        long checkDelayMs = base.checkDelayMs();
        long generateDelayMs = base.generateDelayMs();
        long finalizeDelayMs = base.finalizeDelayMs();
        if (request.getDelaysMs() != null) {
            for (Map.Entry<String, Long> entry : request.getDelaysMs().entrySet()) {
                String stage = entry.getKey() == null ? "" : entry.getKey().trim().toUpperCase();
                long delay = validateDelay(entry.getKey(), entry.getValue());
                switch (stage) {
                    case TaskStage.CHECK -> checkDelayMs = delay;
                    case TaskStage.GENERATE -> generateDelayMs = delay;
                    case TaskStage.FINALIZE -> finalizeDelayMs = delay;
                    default -> throw new BusinessException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
                            "delaysMs 仅支持 CHECK / GENERATE / FINALIZE");
                }
            }
        }

        String failStage = request.isFailStagePresent() ? normalizeFailStage(request.getFailStage()) : base.failStage();
        String failReason;
        if (request.isFailReasonPresent()) {
            failReason = normalizeFailReason(request.getFailReason());
        } else if (request.isFailStagePresent() && failStage == null) {
            // 关闭失败模拟时清空上一次的失败原因
            failReason = null;
        } else {
            failReason = base.failReason();
        }

        current = new SimulationSettings(checkDelayMs, generateDelayMs, finalizeDelayMs, failStage, failReason);
        return toResponse(current);
    }

    private long validateDelay(String stage, Long value) {
        if (value == null || value < 0 || value > MAX_DELAY_MS) {
            throw new BusinessException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
                    "阶段 " + stage + " 的耗时必须是 0 到 " + MAX_DELAY_MS + " 之间的毫秒数");
        }
        return value;
    }

    private String normalizeFailStage(String failStage) {
        if (failStage == null) {
            return null;
        }
        String normalized = failStage.trim().toUpperCase();
        if (normalized.isEmpty()) {
            return null;
        }
        if (!SUPPORTED_STAGES.contains(normalized)) {
            throw new BusinessException("VALIDATION_FAILED", HttpStatus.BAD_REQUEST,
                    "failStage 只能是 CHECK / GENERATE / FINALIZE 或 null");
        }
        return normalized;
    }

    private String normalizeFailReason(String failReason) {
        if (failReason == null) {
            return null;
        }
        String trimmed = failReason.trim();
        return trimmed.isEmpty() ? null : trimmed;
    }

    private SimulationResponse toResponse(SimulationSettings settings) {
        Map<String, Long> delaysMs = new LinkedHashMap<>();
        delaysMs.put(TaskStage.CHECK, settings.checkDelayMs());
        delaysMs.put(TaskStage.GENERATE, settings.generateDelayMs());
        delaysMs.put(TaskStage.FINALIZE, settings.finalizeDelayMs());
        return new SimulationResponse(properties.isEnabled(), delaysMs, settings.failStage(), settings.failReason());
    }
}
