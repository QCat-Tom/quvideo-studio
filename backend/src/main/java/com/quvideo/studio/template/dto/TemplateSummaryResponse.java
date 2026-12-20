package com.quvideo.studio.template.dto;

public class TemplateSummaryResponse {

    private final String id;
    private final String title;
    private final String category;
    private final String coverUrl;
    private final String description;
    private final Integer requiredImageCount;

    public TemplateSummaryResponse(String id, String title, String category, String coverUrl,
                                   String description, Integer requiredImageCount) {
        this.id = id;
        this.title = title;
        this.category = category;
        this.coverUrl = coverUrl;
        this.description = description;
        this.requiredImageCount = requiredImageCount;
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
}
