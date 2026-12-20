package com.quvideo.studio.template.service;

import com.quvideo.studio.common.BusinessException;
import com.quvideo.studio.template.dto.CategoryResponse;
import com.quvideo.studio.template.dto.TemplateDetailResponse;
import com.quvideo.studio.template.dto.TemplateListResponse;
import com.quvideo.studio.template.dto.TemplateSummaryResponse;
import com.quvideo.studio.template.entity.TemplateCategoryEntity;
import com.quvideo.studio.template.entity.TemplateEntity;
import com.quvideo.studio.template.mapper.TemplateCategoryMapper;
import com.quvideo.studio.template.mapper.TemplateMapper;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.Arrays;
import java.util.List;

@Service
public class TemplateService {

    private final TemplateCategoryMapper templateCategoryMapper;
    private final TemplateMapper templateMapper;

    public TemplateService(TemplateCategoryMapper templateCategoryMapper, TemplateMapper templateMapper) {
        this.templateCategoryMapper = templateCategoryMapper;
        this.templateMapper = templateMapper;
    }

    public TemplateListResponse listTemplates(String category) {
        String normalizedCategory = normalizeCategory(category);

        List<CategoryResponse> categories = templateCategoryMapper.selectAllOrdered().stream()
                .map(this::toCategoryResponse)
                .toList();

        List<TemplateSummaryResponse> templates = templateMapper.selectEnabled(normalizedCategory).stream()
                .map(this::toSummaryResponse)
                .toList();

        return new TemplateListResponse(categories, templates);
    }

    public TemplateDetailResponse getTemplate(String id) {
        TemplateEntity entity = templateMapper.selectEnabledById(id);
        if (entity == null) {
            throw new BusinessException("TEMPLATE_NOT_FOUND", HttpStatus.NOT_FOUND, "模板不存在或已禁用");
        }
        return new TemplateDetailResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getCategory(),
                entity.getCoverUrl(),
                entity.getDescription(),
                entity.getRequiredImageCount(),
                splitMimeTypes(entity.getAcceptedMimeTypes()),
                entity.getMaxFileSizeBytes());
    }

    private String normalizeCategory(String category) {
        if (category == null || category.isBlank() || "all".equalsIgnoreCase(category.trim())) {
            return null;
        }
        return category.trim();
    }

    private List<String> splitMimeTypes(String acceptedMimeTypes) {
        if (acceptedMimeTypes == null || acceptedMimeTypes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(acceptedMimeTypes.split(","))
                .map(String::trim)
                .filter(value -> !value.isEmpty())
                .toList();
    }

    private CategoryResponse toCategoryResponse(TemplateCategoryEntity entity) {
        return new CategoryResponse(entity.getCode(), entity.getName(), entity.getSortOrder());
    }

    private TemplateSummaryResponse toSummaryResponse(TemplateEntity entity) {
        return new TemplateSummaryResponse(
                entity.getId(),
                entity.getTitle(),
                entity.getCategory(),
                entity.getCoverUrl(),
                entity.getDescription(),
                entity.getRequiredImageCount());
    }
}
