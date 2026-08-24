package com.repaircontrol.config;

import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "app.files")
public class FileStorageProperties {
    private String storagePath = "./uploads";
    private long maxPhotoBytes = 10 * 1024 * 1024;
    private int minPhotoCount = 1;
    private int maxPhotoCount = 10;

    public String getStoragePath() {
        return storagePath;
    }

    public void setStoragePath(String storagePath) {
        this.storagePath = storagePath;
    }

    public long getMaxPhotoBytes() {
        return maxPhotoBytes;
    }

    public void setMaxPhotoBytes(long maxPhotoBytes) {
        this.maxPhotoBytes = maxPhotoBytes;
    }

    public int getMinPhotoCount() {
        return minPhotoCount;
    }

    public void setMinPhotoCount(int minPhotoCount) {
        this.minPhotoCount = minPhotoCount;
    }

    public int getMaxPhotoCount() {
        return maxPhotoCount;
    }

    public void setMaxPhotoCount(int maxPhotoCount) {
        this.maxPhotoCount = maxPhotoCount;
    }
}
