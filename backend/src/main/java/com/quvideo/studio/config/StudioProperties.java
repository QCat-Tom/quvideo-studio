package com.quvideo.studio.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "studio")
public class StudioProperties {

    /** 演示素材根目录，默认相对 backend 工作目录的 ../assets */
    private String assetsRoot = "../assets";

    /** 运行期存储根目录，默认相对 backend 工作目录的 storage */
    private String storageRoot = "storage";

    public String getAssetsRoot() {
        return assetsRoot;
    }

    public void setAssetsRoot(String assetsRoot) {
        this.assetsRoot = assetsRoot;
    }

    public String getStorageRoot() {
        return storageRoot;
    }

    public void setStorageRoot(String storageRoot) {
        this.storageRoot = storageRoot;
    }
}
