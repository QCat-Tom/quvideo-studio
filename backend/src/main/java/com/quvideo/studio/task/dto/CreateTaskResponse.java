package com.quvideo.studio.task.dto;

import java.time.LocalDateTime;

public class CreateTaskResponse {

    private final String taskId;
    private final String status;
    private final String currentStage;
    private final LocalDateTime createdAt;

    public CreateTaskResponse(String taskId, String status, String currentStage, LocalDateTime createdAt) {
        this.taskId = taskId;
        this.status = status;
        this.currentStage = currentStage;
        this.createdAt = createdAt;
    }

    public String getTaskId() {
        return taskId;
    }

    public String getStatus() {
        return status;
    }

    public String getCurrentStage() {
        return currentStage;
    }

    public LocalDateTime getCreatedAt() {
        return createdAt;
    }
}
