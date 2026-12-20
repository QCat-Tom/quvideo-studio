package com.quvideo.studio.task.dto;

import com.quvideo.studio.task.entity.CreationTaskView;

import java.time.LocalDateTime;

public class TaskDetailResponse {

    private final String id;
    private final String templateId;
    private final String templateTitle;
    private final String templateCoverUrl;
    private final String status;
    private final String currentStage;
    private final String failureStage;
    private final String failureReason;
    private final String resultUrl;
    private final LocalDateTime createdAt;
    private final LocalDateTime updatedAt;
    private final LocalDateTime finishedAt;

    public TaskDetailResponse(String id, String templateId, String templateTitle, String templateCoverUrl,
                              String status, String currentStage, String failureStage, String failureReason,
                              String resultUrl, LocalDateTime createdAt, LocalDateTime updatedAt,
                              LocalDateTime finishedAt) {
        this.id = id;
        this.templateId = templateId;
        this.templateTitle = templateTitle;
        this.templateCoverUrl = templateCoverUrl;
        this.status = status;
        this.currentStage = currentStage;
        this.failureStage = failureStage;
        this.failureReason = failureReason;
        this.resultUrl = resultUrl;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.finishedAt = finishedAt;
    }

    public static TaskDetailResponse from(CreationTaskView view) {
        return new TaskDetailResponse(
                view.getId(),
                view.getTemplateId(),
                view.getTemplateTitle(),
                view.getTemplateCoverUrl(),
                view.getStatus(),
                view.getCurrentStage(),
                view.getFailureStage(),
                view.getFailureReason(),
                view.getResultUrl(),
                view.getCreatedAt(),
                view.getUpdatedAt(),
                view.getFinishedAt());
    }

    public String getId() {
        return id;
    }

    public String getTemplateId() {
        return templateId;
    }

    public String getTemplateTitle() {
        return templateTitle;
    }

    public String getTemplateCoverUrl() {
        return templateCoverUrl;
    }

    public String getStatus() {
        return status;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public String getFailureStage() {
        return failureStage;
    }

    public String getFailureReason() {
        return failureReason;
    }

    public String getResultUrl() {
        return resultUrl;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }

    public LocalDateTime getUpdatedAt() {
        return updatedAt;
    }

    public LocalDateTime getFinishedAt() {
        return finishedAt;
    }
}
