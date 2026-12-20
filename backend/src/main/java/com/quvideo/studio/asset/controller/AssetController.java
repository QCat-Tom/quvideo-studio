package com.quvideo.studio.asset.controller;

import com.quvideo.studio.asset.dto.AssetUploadResponse;
import com.quvideo.studio.asset.service.AssetService;
import com.quvideo.studio.auth.UserContext;
import org.springframework.core.io.FileSystemResource;
import org.springframework.core.io.Resource;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/assets")
public class AssetController {

    private final AssetService assetService;

    public AssetController(AssetService assetService) {
        this.assetService = assetService;
    }

    @PostMapping
    public ResponseEntity<AssetUploadResponse> upload(@RequestParam("file") MultipartFile file,
                                                      @RequestParam("templateId") String templateId) {
        Long userId = UserContext.require().id();
        AssetUploadResponse response = assetService.upload(userId, templateId, file);
        return ResponseEntity.status(HttpStatus.CREATED).body(response);
    }

    @GetMapping("/{assetId}/content")
    public ResponseEntity<Resource> getContent(@PathVariable String assetId) {
        Long userId = UserContext.require().id();
        AssetService.AssetContent content = assetService.loadContent(userId, assetId);
        return ResponseEntity.ok()
                .contentType(MediaType.parseMediaType(content.mimeType()))
                .header(HttpHeaders.CACHE_CONTROL, "private, max-age=3600")
                .body(new FileSystemResource(content.path()));
    }
}
