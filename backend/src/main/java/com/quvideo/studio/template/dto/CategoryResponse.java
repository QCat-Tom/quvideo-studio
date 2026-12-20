package com.quvideo.studio.template.dto;

public class CategoryResponse {

    private final String code;
    private final String name;
    private final Integer sortOrder;

    public CategoryResponse(String code, String name, Integer sortOrder) {
        this.code = code;
        this.name = name;
        this.sortOrder = sortOrder;
    }

    public String getCode() {
        return code;
    }

    public String getName() {
        return name;
    }

    public Integer getSortOrder() {
        return sortOrder;
    }
}
