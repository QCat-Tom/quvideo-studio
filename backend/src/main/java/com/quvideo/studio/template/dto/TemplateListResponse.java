package com.quvideo.studio.template.dto;

import java.util.List;

public class TemplateListResponse {

    private final List<CategoryResponse> categories;
    private final List<TemplateSummaryResponse> templates;

    public TemplateListResponse(List<CategoryResponse> categories, List<TemplateSummaryResponse> templates) {
        this.categories = categories;
        this.templates = templates;
    }

    public List<CategoryResponse> getCategories() {
        return categories;
    }

    public List<TemplateSummaryResponse> getTemplates() {
        return templates;
    }
}
