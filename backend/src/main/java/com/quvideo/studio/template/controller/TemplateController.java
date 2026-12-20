package com.quvideo.studio.template.controller;

import com.quvideo.studio.template.dto.TemplateDetailResponse;
import com.quvideo.studio.template.dto.TemplateListResponse;
import com.quvideo.studio.template.service.TemplateService;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/templates")
public class TemplateController {

    private final TemplateService templateService;

    public TemplateController(TemplateService templateService) {
        this.templateService = templateService;
    }

    @GetMapping
    public TemplateListResponse listTemplates(@RequestParam(required = false) String category) {
        return templateService.listTemplates(category);
    }

    @GetMapping("/{id}")
    public TemplateDetailResponse getTemplate(@PathVariable String id) {
        return templateService.getTemplate(id);
    }
}
