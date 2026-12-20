package com.quvideo.studio.task;

import com.quvideo.studio.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

import java.util.List;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskAcceptanceValidationTest extends AbstractApiIntegrationTest {

    @Test
    @DisplayName("assetIds 数量与模板要求不符返回 400 + ASSET_COUNT_MISMATCH")
    void taskCreationRejectsAssetCountMismatch() throws Exception {
        String singleAssetId = uploadSampleJpeg(DEMO_SESSION_TOKEN, TWO_IMAGE_TEMPLATE_ID);

        mockMvc.perform(post("/api/tasks")
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskRequest(
                                TWO_IMAGE_TEMPLATE_ID, List.of(singleAssetId)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSET_COUNT_MISMATCH"));

        assertThatNoTaskCreated();
    }

    @Test
    @DisplayName("使用他人 asset 提交任务返回 400 + ASSET_INVALID")
    void taskCreationRejectsAssetOwnedByAnotherUser() throws Exception {
        String aliceAssetOne = uploadSampleJpeg(ALICE_SESSION_TOKEN, TWO_IMAGE_TEMPLATE_ID);
        String aliceAssetTwo = uploadSampleJpeg(ALICE_SESSION_TOKEN, TWO_IMAGE_TEMPLATE_ID);

        mockMvc.perform(post("/api/tasks")
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskRequest(
                                TWO_IMAGE_TEMPLATE_ID, List.of(aliceAssetOne, aliceAssetTwo)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSET_INVALID"));

        // 混合自己的素材与他人的素材同样被拒
        String demoAsset = uploadSampleJpeg(DEMO_SESSION_TOKEN, TWO_IMAGE_TEMPLATE_ID);
        mockMvc.perform(post("/api/tasks")
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(new TaskRequest(
                                TWO_IMAGE_TEMPLATE_ID, List.of(demoAsset, aliceAssetOne)))))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("ASSET_INVALID"));

        assertThatNoTaskCreated();
    }

    private void assertThatNoTaskCreated() {
        Long count = jdbcTemplate.queryForObject("SELECT COUNT(*) FROM creation_task", Long.class);
        assertThat(count).isZero();
    }

    private record TaskRequest(String templateId, List<String> assetIds) {
    }
}
