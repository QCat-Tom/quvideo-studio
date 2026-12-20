package com.quvideo.studio.template;

import com.quvideo.studio.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TemplateApiTest extends AbstractApiIntegrationTest {

    @Test
    @DisplayName("不存在模板详情返回 404 + TEMPLATE_NOT_FOUND")
    void templateDetailNotFoundReturns404() throws Exception {
        mockMvc.perform(get("/api/templates/{id}", "not-exist"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TEMPLATE_NOT_FOUND"));
    }
}
