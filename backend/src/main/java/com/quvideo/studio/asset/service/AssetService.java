package com.quvideo.studio.asset.service;

import com.quvideo.studio.asset.dto.AssetUploadResponse;
import com.quvideo.studio.asset.entity.UploadedAssetEntity;
import com.quvideo.studio.asset.mapper.UploadedAssetMapper;
import com.quvideo.studio.common.BusinessException;
import com.quvideo.studio.config.StudioProperties;
import com.quvideo.studio.template.entity.TemplateEntity;
import com.quvideo.studio.template.mapper.TemplateMapper;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.UUID;

@Service
public class AssetService {

    private static final Logger log = LoggerFactory.getLogger(AssetService.class);

    /** 扩展名与 MIME 必须一一对应，避免仅凭 Content-Type 放行伪造文件 */
    private static final Map<String, String> EXTENSION_MIME_TYPES = new LinkedHashMap<>();

    static {
        EXTENSION_MIME_TYPES.put("jpg", "image/jpeg");
        EXTENSION_MIME_TYPES.put("jpeg", "image/jpeg");
        EXTENSION_MIME_TYPES.put("png", "image/png");
    }

    private final UploadedAssetMapper uploadedAssetMapper;
    private final TemplateMapper templateMapper;
    private final StudioProperties studioProperties;

    public AssetService(UploadedAssetMapper uploadedAssetMapper, TemplateMapper templateMapper,
                        StudioProperties studioProperties) {
        this.uploadedAssetMapper = uploadedAssetMapper;
        this.templateMapper = templateMapper;
        this.studioProperties = studioProperties;
    }

    public AssetUploadResponse upload(Long userId, String templateId, MultipartFile file) {
        TemplateEntity template = templateMapper.selectEnabledById(templateId);
        if (template == null) {
            throw new BusinessException("TEMPLATE_NOT_FOUND", HttpStatus.NOT_FOUND, "模板不存在或已禁用");
        }

        if (file == null || file.getSize() == 0) {
            throw new BusinessException("EMPTY_FILE", HttpStatus.BAD_REQUEST, "上传文件为空");
        }

        String extension = resolveExtension(file.getOriginalFilename());
        String mimeType = normalizeMimeType(file.getContentType());
        List<String> acceptedMimeTypes = splitMimeTypes(template.getAcceptedMimeTypes());
        String expectedMimeType = extension == null ? null : EXTENSION_MIME_TYPES.get(extension);
        if (expectedMimeType == null
                || !expectedMimeType.equals(mimeType)
                || !acceptedMimeTypes.contains(mimeType)) {
            throw new BusinessException("FILE_TYPE_NOT_ALLOWED", HttpStatus.UNSUPPORTED_MEDIA_TYPE,
                    "文件类型不在模板允许范围内");
        }

        if (file.getSize() > template.getMaxFileSizeBytes()) {
            throw new BusinessException("FILE_TOO_LARGE", HttpStatus.PAYLOAD_TOO_LARGE, "文件超过模板允许大小");
        }

        String assetId = UUID.randomUUID().toString();
        String storedPath = "uploads/" + userId + "/" + assetId + "." + extension;
        Path storageRoot = resolveStorageRoot();
        Path target = storageRoot.resolve(storedPath).normalize();
        if (!target.startsWith(storageRoot)) {
            throw new BusinessException("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, "素材存储路径不合法");
        }

        try {
            Files.createDirectories(target.getParent());
            file.transferTo(target);
        } catch (IOException ex) {
            log.error("素材落盘失败：assetId={}, path={}", assetId, storedPath, ex);
            throw new BusinessException("INTERNAL_ERROR", HttpStatus.INTERNAL_SERVER_ERROR, "素材保存失败");
        }

        UploadedAssetEntity asset = new UploadedAssetEntity();
        asset.setId(assetId);
        asset.setUserId(userId);
        asset.setTemplateId(templateId);
        asset.setOriginalFilename(file.getOriginalFilename());
        asset.setStoredPath(storedPath);
        asset.setMimeType(mimeType);
        asset.setSizeBytes(file.getSize());
        uploadedAssetMapper.insert(asset);

        return new AssetUploadResponse(assetId, "/api/assets/" + assetId + "/content",
                mimeType, file.getSize(), file.getOriginalFilename());
    }

    public AssetContent loadContent(Long userId, String assetId) {
        UploadedAssetEntity asset = uploadedAssetMapper.selectByIdAndUserId(assetId, userId);
        if (asset == null) {
            throw new BusinessException("ASSET_NOT_FOUND", HttpStatus.NOT_FOUND, "素材不存在或无权访问");
        }
        Path storageRoot = resolveStorageRoot();
        Path target = storageRoot.resolve(asset.getStoredPath()).normalize();
        if (!target.startsWith(storageRoot) || !Files.isRegularFile(target)) {
            throw new BusinessException("ASSET_NOT_FOUND", HttpStatus.NOT_FOUND, "素材不存在或无权访问");
        }
        return new AssetContent(target, asset.getMimeType());
    }

    private Path resolveStorageRoot() {
        return Paths.get(studioProperties.getStorageRoot()).toAbsolutePath().normalize();
    }

    private String resolveExtension(String originalFilename) {
        String extension = StringUtils.getFilenameExtension(originalFilename);
        return extension == null ? null : extension.trim().toLowerCase(Locale.ROOT);
    }

    private String normalizeMimeType(String contentType) {
        if (contentType == null) {
            return "";
        }
        return contentType.split(";")[0].trim().toLowerCase(Locale.ROOT);
    }

    private List<String> splitMimeTypes(String acceptedMimeTypes) {
        if (acceptedMimeTypes == null || acceptedMimeTypes.isBlank()) {
            return List.of();
        }
        return Arrays.stream(acceptedMimeTypes.split(","))
                .map(value -> value.trim().toLowerCase(Locale.ROOT))
                .filter(value -> !value.isEmpty())
                .toList();
    }

    public record AssetContent(Path path, String mimeType) {
    }
}
