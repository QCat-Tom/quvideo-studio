package com.quvideo.studio.task.dto;

import jakarta.validation.constraints.NotBlank;

import java.util.List;

public class CreateTaskRequest {

    @NotBlank(message = "模板 ID 不能为空")
    private String templateId;

    private List<String> assetIds;

    public String getTemplateId() {
        return templateId;
    }

    public void setTemplateId(String templateId) {
        this.templateId = templateId;
    }

    public List<String> getAssetIds() {
        return assetIds;
    }

    public void setAssetIds(List<String> assetIds) {
        this.assetIds = assetIds;
    }
}
