package com.quvideo.studio.config;

import jakarta.annotation.PostConstruct;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Component;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

/**
 * 启动时创建运行期存储目录：storage/uploads、storage/results。
 */
@Component
public class StorageInitializer {

    private static final Logger log = LoggerFactory.getLogger(StorageInitializer.class);

    private final StudioProperties studioProperties;

    public StorageInitializer(StudioProperties studioProperties) {
        this.studioProperties = studioProperties;
    }

    @PostConstruct
    public void createStorageDirectories() {
        Path root = Paths.get(studioProperties.getStorageRoot()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(root.resolve("uploads"));
            Files.createDirectories(root.resolve("results"));
            log.info("存储目录已就绪：{}", root);
        } catch (IOException ex) {
            throw new IllegalStateException("无法创建存储目录：" + root, ex);
        }
    }
}
