package com.quvideo.studio.task;

import com.fasterxml.jackson.databind.JsonNode;
import com.quvideo.studio.simulation.dto.SimulationUpdateRequest;
import com.quvideo.studio.simulation.service.SimulationService;
import com.quvideo.studio.support.AbstractApiIntegrationTest;
import com.quvideo.studio.task.service.TaskStateService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.mock.mockito.SpyBean;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class TaskExecutionFlowTest extends AbstractApiIntegrationTest {

    /** 记录阶段写入的调用顺序，不修改生产表结构与业务代码 */
    @SpyBean
    private TaskStateService taskStateService;

    @Autowired
    private SimulationService simulationService;

    @BeforeEach
    void resetSimulation() {
        SimulationUpdateRequest request = new SimulationUpdateRequest();
        request.setFailStage(null);
        simulationService.update(request);
    }

    @Test
    @DisplayName("用例1：正常任务按 CHECK → GENERATE → FINALIZE 推进，最终 SUCCEEDED 且 resultUrl 非空")
    void normalTaskRunsStagesInOrderAndSucceeds() throws Exception {
        String taskId = submitTwoImageTask(DEMO_SESSION_TOKEN);

        JsonNode task = awaitTerminalTask(DEMO_SESSION_TOKEN, taskId);

        assertThat(task.get("status").asText()).isEqualTo("SUCCEEDED");
        assertThat(task.get("currentStage").asText()).isEqualTo("FINISHED");
        assertThat(task.get("failureStage").isNull()).isTrue();
        assertThat(task.get("resultUrl").asText()).isEqualTo("/results/" + taskId + ".png");
        assertThat(task.get("finishedAt").isNull()).isFalse();
        assertThat(resultFile(taskId)).isRegularFile();

        mockMvc.perform(get("/results/{fileName}", taskId + ".png"))
                .andExpect(status().isOk());
    }

    @Test
    @DisplayName("用例2：阶段写入严格按 CHECK → GENERATE → FINALIZE 顺序，不跳步、不重排")
    void stageUpdatesStrictlyFollowCheckGenerateFinalize() throws Exception {
        String taskId = submitTwoImageTask(DEMO_SESSION_TOKEN);

        awaitTerminalTask(DEMO_SESSION_TOKEN, taskId);

        InOrder inOrder = inOrder(taskStateService);
        inOrder.verify(taskStateService).markStage(taskId, TaskStage.CHECK);
        inOrder.verify(taskStateService).markStage(taskId, TaskStage.GENERATE);
        inOrder.verify(taskStateService).markStage(taskId, TaskStage.FINALIZE);
        inOrder.verify(taskStateService).markSucceeded(eq(taskId), anyString());

        verify(taskStateService, times(1)).markStage(taskId, TaskStage.CHECK);
        verify(taskStateService, times(1)).markStage(taskId, TaskStage.GENERATE);
        verify(taskStateService, times(1)).markStage(taskId, TaskStage.FINALIZE);
    }

    @Test
    @DisplayName("用例3：failStage=GENERATE 时任务 FAILED，FINALIZE 从未执行且 resultUrl 为空")
    void failAtGenerateStopsBeforeFinalize() throws Exception {
        setFailStage(TaskStage.GENERATE, "模拟生成服务超时");
        String taskId = submitTwoImageTask(DEMO_SESSION_TOKEN);

        JsonNode task = awaitTerminalTask(DEMO_SESSION_TOKEN, taskId);

        assertThat(task.get("status").asText()).isEqualTo("FAILED");
        assertThat(task.get("currentStage").asText()).isEqualTo(TaskStage.GENERATE);
        assertThat(task.get("failureStage").asText()).isEqualTo(TaskStage.GENERATE);
        assertThat(task.get("failureReason").asText()).isEqualTo("模拟生成服务超时");
        assertThat(task.get("resultUrl").isNull()).isTrue();
        assertThat(task.get("finishedAt").isNull()).isFalse();
        assertThat(Files.exists(resultFile(taskId))).isFalse();

        InOrder inOrder = inOrder(taskStateService);
        inOrder.verify(taskStateService).markStage(taskId, TaskStage.CHECK);
        inOrder.verify(taskStateService).markStage(taskId, TaskStage.GENERATE);
        inOrder.verify(taskStateService).markFailed(taskId, TaskStage.GENERATE, "模拟生成服务超时");
        verify(taskStateService, never()).markStage(taskId, TaskStage.FINALIZE);
        verify(taskStateService, never()).markSucceeded(eq(taskId), anyString());
    }

    @Test
    @DisplayName("用例4：failStage=CHECK 时 GENERATE、FINALIZE 均未执行")
    void failAtCheckNeverRunsGenerateOrFinalize() throws Exception {
        setFailStage(TaskStage.CHECK, null);
        String taskId = submitTwoImageTask(DEMO_SESSION_TOKEN);

        JsonNode task = awaitTerminalTask(DEMO_SESSION_TOKEN, taskId);

        assertThat(task.get("status").asText()).isEqualTo("FAILED");
        assertThat(task.get("failureStage").asText()).isEqualTo(TaskStage.CHECK);
        assertThat(task.get("failureReason").asText()).isEqualTo("模拟素材检查失败");
        assertThat(task.get("resultUrl").isNull()).isTrue();

        verify(taskStateService, never()).markStage(taskId, TaskStage.GENERATE);
        verify(taskStateService, never()).markStage(taskId, TaskStage.FINALIZE);
        verify(taskStateService, never()).markSucceeded(eq(taskId), anyString());
    }

    @Test
    @DisplayName("用例5：已成功任务再查询 5 次，status 与 currentStage 不变")
    void queryingSucceededTaskKeepsStatusStable() throws Exception {
        String taskId = submitTwoImageTask(DEMO_SESSION_TOKEN);
        JsonNode completed = awaitTerminalTask(DEMO_SESSION_TOKEN, taskId);

        String status = completed.get("status").asText();
        String currentStage = completed.get("currentStage").asText();
        String updatedAt = completed.get("updatedAt").asText();

        for (int i = 0; i < 5; i++) {
            JsonNode queried = getTask(DEMO_SESSION_TOKEN, taskId);
            assertThat(queried.get("status").asText()).isEqualTo(status);
            assertThat(queried.get("currentStage").asText()).isEqualTo(currentStage);
            assertThat(queried.get("updatedAt").asText()).isEqualTo(updatedAt);
        }
    }

    private void setFailStage(String failStage, String failReason) {
        SimulationUpdateRequest request = new SimulationUpdateRequest();
        request.setFailStage(failStage);
        request.setFailReason(failReason);
        simulationService.update(request);
    }

    private Path resultFile(String taskId) {
        return Paths.get(studioProperties.getStorageRoot(), "results", taskId + ".png")
                .toAbsolutePath()
                .normalize();
    }
}
