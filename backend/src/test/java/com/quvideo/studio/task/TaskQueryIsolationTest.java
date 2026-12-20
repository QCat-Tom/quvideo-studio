package com.quvideo.studio.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.quvideo.studio.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;

import java.time.LocalDateTime;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskQueryIsolationTest extends AbstractApiIntegrationTest {

    @Test
    @DisplayName("用户 A 无法查询用户 B 的任务，返回 404 + TASK_NOT_FOUND")
    void userCannotReadAnotherUsersTask() throws Exception {
        String aliceTaskId = insertTask(ALICE_USER_ID, TWO_IMAGE_TEMPLATE_ID, "SUCCEEDED", "FINISHED",
                "/results/" + "alice-task" + ".png", LocalDateTime.now());

        mockMvc.perform(get("/api/tasks/{taskId}", aliceTaskId).cookie(sessionCookie(DEMO_SESSION_TOKEN)))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("TASK_NOT_FOUND"));

        mockMvc.perform(get("/api/tasks/{taskId}", aliceTaskId).cookie(sessionCookie(ALICE_SESSION_TOKEN)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(aliceTaskId));
    }

    @Test
    @DisplayName("GET /api/tasks 只返回当前用户记录，且按创建时间倒序")
    void taskListContainsOnlyCurrentUserOrderedByCreatedAtDesc() throws Exception {
        LocalDateTime base = LocalDateTime.now().minusMinutes(10).withNano(0);
        String olderDemoTask = insertTask(DEMO_USER_ID, TWO_IMAGE_TEMPLATE_ID, "SUCCEEDED", "FINISHED",
                "/results/older.png", base);
        String newerDemoTask = insertTask(DEMO_USER_ID, ONE_IMAGE_TEMPLATE_ID, "SUCCEEDED", "FINISHED",
                "/results/newer.png", base.plusMinutes(5));
        String aliceTask = insertTask(ALICE_USER_ID, TWO_IMAGE_TEMPLATE_ID, "SUCCEEDED", "FINISHED",
                "/results/alice.png", base.plusMinutes(8));

        JsonNode items = readJson(mockMvc.perform(get("/api/tasks").cookie(sessionCookie(DEMO_SESSION_TOKEN)))
                .andExpect(status().isOk())
                .andReturn()).get("items");

        assertThat(items).hasSize(2);
        assertThat(items.get(0).get("id").asText()).isEqualTo(newerDemoTask);
        assertThat(items.get(1).get("id").asText()).isEqualTo(olderDemoTask);
        for (JsonNode item : items) {
            assertThat(item.get("id").asText()).isNotEqualTo(aliceTask);
            assertThat(item.get("templateTitle").asText()).isNotBlank();
        }
    }
}
