package com.healthcare.healthcaremanagement.config;

import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.stereotype.Component;

import java.util.List;

@Component
@ConfigurationProperties(prefix = "app.upload")
public class StorageProperties {

    /** Absolute or relative directory where medical images will be stored. */
    private String dir = "./uploads/";

    /** Maximum allowed file size per upload, in bytes. Default 5 MB. */
    private long maxBytes = 5 * 1024 * 1024;

    /** Allowed MIME content types. */
    private List<String> allowedTypes = List.of("image/jpeg", "image/png");

    public String getDir() { return dir; }
    public void setDir(String dir) { this.dir = dir; }

    public long getMaxBytes() { return maxBytes; }
    public void setMaxBytes(long maxBytes) { this.maxBytes = maxBytes; }

    public List<String> getAllowedTypes() { return allowedTypes; }
    public void setAllowedTypes(List<String> allowedTypes) { this.allowedTypes = allowedTypes; }
}