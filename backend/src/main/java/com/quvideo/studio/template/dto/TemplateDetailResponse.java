package com.quvideo.studio.template.dto;

import java.util.List;

public class TemplateDetailResponse {

    private final String id;
    private final String title;
    private final String category;
    private final String coverUrl;
    private final String description;
    private final Integer requiredImageCount;
    private final List<String> acceptedMimeTypes;
    private final Long maxFileSizeBytes;

    public TemplateDetailResponse(String id, String title, String category, String coverUrl,
                                  String description, Integer requiredImageCount,
                                  List<String> acceptedMimeTypes, Long maxFileSizeBytes) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.coverUrl = coverUrl;
        this.description = description;
        this.requiredImageCount = requiredImageCount;
        this.acceptedMimeTypes = acceptedMimeTypes;
        this.maxFileSizeBytes = maxFileSizeBytes;
    }

    public String getId() {
        return id;
    }

    public String getTitle() {
        return title;
    }

    public String getCategory() {
        return category;
    }

    public String getCoverUrl() {
        return coverUrl;
    }

    public String getDescription() {
        return description;
    }

    public Integer getRequiredImageCount() {
        return requiredImageCount;
    }

    public List<String> getAcceptedMimeTypes() {
        return acceptedMimeTypes;
    }

    public Long getMaxFileSizeBytes() {
        return maxFileSizeBytes;
    }
}
