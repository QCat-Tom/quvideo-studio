package com.quvideo.studio.asset.dto;

public class AssetUploadResponse {

    private final String assetId;
    private final String url;
    private final String mimeType;
    private final Long sizeBytes;
    private final String originalFilename;

    public AssetUploadResponse(String assetId, String url, String mimeType, Long sizeBytes, String originalFilename) {
        this.assetId = assetId;
        this.url = url;
        this.mimeType = mimeType;
        this.sizeBytes = sizeBytes;
        this.originalFilename = originalFilename;
    }

    public String getAssetId() {
        return assetId;
    }

    public String getUrl() {
        return url;
    }

    public String getMimeType() {
        return mimeType;
    }

    public Long getSizeBytes() {
        return sizeBytes;
    }

    public String getOriginalFilename() {
        return originalFilename;
    }
}
