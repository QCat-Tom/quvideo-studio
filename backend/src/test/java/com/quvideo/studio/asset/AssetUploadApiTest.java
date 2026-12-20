package com.quvideo.studio.asset;

import com.fasterxml.jackson.databind.JsonNode;
import com.quvideo.studio.support.AbstractApiIntegrationTest;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;
import org.springframework.mock.web.MockMultipartFile;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.multipart;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.header;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class AssetUploadApiTest extends AbstractApiIntegrationTest {

    @Test
    @DisplayName("上传合法 jpg 成功，可按返回 url 取回内容")
    void uploadAcceptsJpeg() throws Exception {
        byte[] jpeg = sampleJpegBytes();

        JsonNode asset = uploadAsset(DEMO_SESSION_TOKEN, TWO_IMAGE_TEMPLATE_ID,
                "sample-01.jpg", MediaType.IMAGE_JPEG_VALUE, jpeg);

        String assetId = asset.get("assetId").asText();
        assertThat(asset.get("mimeType").asText()).isEqualTo(MediaType.IMAGE_JPEG_VALUE);
        assertThat(asset.get("sizeBytes").asLong()).isEqualTo(jpeg.length);
        assertThat(asset.get("originalFilename").asText()).isEqualTo("sample-01.jpg");
        assertThat(asset.get("url").asText()).isEqualTo("/api/assets/" + assetId + "/content");

        mockMvc.perform(get("/api/assets/{assetId}/content", assetId)
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN)))
                .andExpect(status().isOk())
                .andExpect(content().contentType(MediaType.IMAGE_JPEG))
                .andExpect(content().bytes(jpeg))
                .andExpect(header().string("Cache-Control", containsString("private")));
    }

    @Test
    @DisplayName("上传 .txt 返回 415 + FILE_TYPE_NOT_ALLOWED")
    void uploadRejectsTxtWith415() throws Exception {
        mockMvc.perform(multipart("/api/assets")
                        .file(new MockMultipartFile("file", "notes.txt",
                                MediaType.TEXT_PLAIN_VALUE, "not an image".getBytes()))
                        .param("templateId", TWO_IMAGE_TEMPLATE_ID)
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN)))
                .andExpect(status().isUnsupportedMediaType())
                .andExpect(jsonPath("$.code").value("FILE_TYPE_NOT_ALLOWED"));

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM uploaded_asset", Long.class)).isZero();
    }

    @Test
    @DisplayName("上传超过模板大小限制返回 413 + FILE_TOO_LARGE")
    void uploadRejectsFileOverTemplateLimitWith413() throws Exception {
        int maxFileSizeBytes = 5 * 1024 * 1024;
        byte[] oversize = new byte[maxFileSizeBytes + 1024];

        mockMvc.perform(multipart("/api/assets")
                        .file(new MockMultipartFile("file", "big.jpg", MediaType.IMAGE_JPEG_VALUE, oversize))
                        .param("templateId", TWO_IMAGE_TEMPLATE_ID)
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN)))
                .andExpect(status().isPayloadTooLarge())
                .andExpect(jsonPath("$.code").value("FILE_TOO_LARGE"));

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM uploaded_asset", Long.class)).isZero();
    }

    @Test
    @DisplayName("上传空文件返回 400 + EMPTY_FILE")
    void uploadRejectsEmptyFileWith400() throws Exception {
        mockMvc.perform(multipart("/api/assets")
                        .file(new MockMultipartFile("file", "empty.jpg",
                                MediaType.IMAGE_JPEG_VALUE, new byte[0]))
                        .param("templateId", TWO_IMAGE_TEMPLATE_ID)
                        .cookie(sessionCookie(DEMO_SESSION_TOKEN)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.code").value("EMPTY_FILE"));

        assertThat(jdbcTemplate.queryForObject("SELECT COUNT(*) FROM uploaded_asset", Long.class)).isZero();
    }
}
