package com.quvideo.studio.support;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.quvideo.studio.config.StudioProperties;
import jakarta.servlet.http.Cookie;
import org.awaitility.Awaitility;
import org.junit.jupiter.api.BeforeEach;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.time.Duration;
import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.stream.Stream;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * 接口级集成测试基类：连接独立测试库，每个用例前清空业务数据并保留用户/模板种子。
 */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
public abstract class AbstractApiIntegrationTest {

    protected static final long DEMO_USER_ID = 1L;
    protected static final long ALICE_USER_ID = 2L;
    protected static final String DEMO_SESSION_TOKEN = "11111111-1111-1111-1111-111111111111";
    protected static final String ALICE_SESSION_TOKEN = "22222222-2222-2222-2222-222222222222";
    protected static final String TWO_IMAGE_TEMPLATE_ID = "demo-postcard";
    protected static final String ONE_IMAGE_TEMPLATE_ID = "demo-cover";

    @Autowired
    protected MockMvc mockMvc;

    @Autowired
    protected ObjectMapper objectMapper;

    @Autowired
    protected JdbcTemplate jdbcTemplate;

    @Autowired
    protected StudioProperties studioProperties;

    @BeforeEach
    void resetBusinessData() throws IOException {
        jdbcTemplate.update("DELETE FROM task_asset");
        jdbcTemplate.update("DELETE FROM creation_task");
        jdbcTemplate.update("DELETE FROM uploaded_asset");
        jdbcTemplate.update("DELETE FROM user_session");
        insertSession(DEMO_SESSION_TOKEN, DEMO_USER_ID);
        insertSession(ALICE_SESSION_TOKEN, ALICE_USER_ID);
        clearStorageDirectory("uploads");
        clearStorageDirectory("results");
    }

    protected void insertSession(String token, long userId) {
        jdbcTemplate.update("INSERT INTO user_session (token, user_id, expires_at) VALUES (?, ?, ?)",
                token, userId, LocalDateTime.now().plusHours(1));
    }

    protected Cookie sessionCookie(String token) {
        return new Cookie("STUDIO_SESSION", token);
    }

    protected JsonNode readJson(MvcResult result) throws IOException {
        return objectMapper.readTree(result.getResponse().getContentAsString(StandardCharsets.UTF_8));
    }

    protected JsonNode uploadAsset(String token, String templateId, String filename,
                                   String contentType, byte[] content) throws Exception {
        MockMultipartFile file = new MockMultipartFile("file", filename, contentType, content);
        MvcResult result = mockMvc.perform(multipart("/api/assets")
                        .file(file)
                        .param("templateId", templateId)
                        .cookie(sessionCookie(token)))
                .andExpect(status().isCreated())
                .andReturn();
        return readJson(result);
    }

    protected String uploadSampleJpeg(String token, String templateId) throws Exception {
        return uploadAsset(token, templateId, "sample.jpg", MediaType.IMAGE_JPEG_VALUE, sampleJpegBytes())
                .get("assetId").asText();
    }

    protected byte[] sampleJpegBytes() throws IOException {
        Path sample = Paths.get(studioProperties.getAssetsRoot(), "samples", "sample-01.jpg");
        return Files.readAllBytes(sample);
    }

    protected JsonNode createTask(String token, String templateId, List<String> assetIds) throws Exception {
        Map<String, Object> body = Map.of("templateId", templateId, "assetIds", assetIds);
        MvcResult result = mockMvc.perform(post("/api/tasks")
                        .cookie(sessionCookie(token))
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(body)))
                .andExpect(status().isAccepted())
                .andReturn();
        return readJson(result);
    }

    /** 用两张示例图提交一个双图模板任务 */
    protected String submitTwoImageTask(String token) throws Exception {
        List<String> assetIds = List.of(
                uploadSampleJpeg(token, TWO_IMAGE_TEMPLATE_ID),
                uploadSampleJpeg(token, TWO_IMAGE_TEMPLATE_ID));
        return createTask(token, TWO_IMAGE_TEMPLATE_ID, assetIds).get("taskId").asText();
    }

    protected JsonNode getTask(String token, String taskId) throws Exception {
        MvcResult result = mockMvc.perform(get("/api/tasks/{taskId}", taskId)
                        .cookie(sessionCookie(token)))
                .andExpect(status().isOk())
                .andReturn();
        return readJson(result);
    }

    protected JsonNode awaitTerminalTask(String token, String taskId) throws Exception {
        Awaitility.await()
                .atMost(Duration.ofSeconds(10))
                .pollInterval(Duration.ofMillis(50))
                .until(() -> isTerminal(getTask(token, taskId)));
        return getTask(token, taskId);
    }

    protected boolean isTerminal(JsonNode task) {
        String status = task.get("status").asText();
        return "SUCCEEDED".equals(status) || "FAILED".equals(status);
    }

    /** 直接落库一个任务，用于查询与隔离用例，避免异步执行干扰 */
    protected String insertTask(long userId, String templateId, String status, String currentStage,
                                String resultUrl, LocalDateTime createdAt) {
        String taskId = UUID.randomUUID().toString();
        LocalDateTime finishedAt = "SUCCEEDED".equals(status) || "FAILED".equals(status) ? createdAt : null;
        jdbcTemplate.update("""
                        INSERT INTO creation_task
                            (id, user_id, template_id, status, current_stage, result_url,
                             created_at, updated_at, finished_at)
                        VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)
                        """,
                taskId, userId, templateId, status, currentStage, resultUrl,
                createdAt, createdAt, finishedAt);
        return taskId;
    }

    private void clearStorageDirectory(String directory) throws IOException {
        Path path = Paths.get(studioProperties.getStorageRoot(), directory).toAbsolutePath().normalize();
        if (!Files.isDirectory(path)) {
            return;
        }
        try (Stream<Path> walk = Files.walk(path)) {
            walk.sorted(Comparator.reverseOrder())
                    .filter(item -> !item.equals(path))
                    .forEach(item -> {
                        try {
                            Files.deleteIfExists(item);
                        } catch (IOException ignored) {
                            // 测试临时文件清理失败不影响断言
                        }
                    });
        }
    }
}
