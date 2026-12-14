package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.config.StorageProperties;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardCopyOption;
import java.util.Locale;
import java.util.UUID;

@Service
public class FileStorageService {

    private static final Logger log = LoggerFactory.getLogger(FileStorageService.class);

    private final StorageProperties properties;
    private final Path uploadRoot;

    public FileStorageService(StorageProperties properties) {
        this.properties = properties;
        this.uploadRoot = Paths.get(properties.getDir()).toAbsolutePath().normalize();
        try {
            Files.createDirectories(this.uploadRoot);
            log.info("File storage root: {}", uploadRoot);
        } catch (IOException e) {
            throw new IllegalStateException(
                    "Could not create upload directory: " + uploadRoot, e);
        }
    }

    public String store(MultipartFile file, String subfolder) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Please select a file to upload.");
        }

        long size = file.getSize();
        if (size > properties.getMaxBytes()) {
            throw new IllegalArgumentException(
                    "File is too large. Maximum allowed size is "
                            + (properties.getMaxBytes() / (1024 * 1024)) + " MB.");
        }

        String contentType = file.getContentType();
        if (contentType == null || properties.getAllowedTypes().stream()
                .noneMatch(t -> t.equalsIgnoreCase(contentType))) {
            throw new IllegalArgumentException(
                    "Unsupported file type. Allowed types: " + properties.getAllowedTypes());
        }

        String original = file.getOriginalFilename();
        String extension = extractExtension(original);
        if (extension == null) {
            throw new IllegalArgumentException(
                    "File name must end with .jpg, .jpeg, or .png");
        }

        if (!extension.equals(".jpg") && !extension.equals(".jpeg") && !extension.equals(".png")) {
            throw new IllegalArgumentException(
                    "Only JPEG and PNG image files are accepted.");
        }

        String storedName = UUID.randomUUID().toString().replace("-", "") + extension;
        String relativePath = subfolder + "/" + storedName;

        Path targetDir = uploadRoot.resolve(subfolder).normalize();
        ensureInsideRoot(targetDir);

        Path target = targetDir.resolve(storedName).normalize();
        ensureInsideRoot(target);

        try {
            Files.createDirectories(targetDir);
            try (InputStream in = file.getInputStream()) {
                Files.copy(in, target, StandardCopyOption.REPLACE_EXISTING);
            }
        } catch (IOException e) {
            log.error("Failed to store file under {}: {}", target, e.getMessage(), e);
            throw new IllegalStateException("Could not store uploaded file. Please try again.");
        }

        log.info("Stored upload: {} ({} bytes, type {})", relativePath, size, contentType);
        return relativePath;
    }

    public void delete(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) return;
        Path p = uploadRoot.resolve(relativePath).normalize();
        ensureInsideRoot(p);
        try {
            Files.deleteIfExists(p);
        } catch (IOException e) {
            log.warn("Could not delete file {}: {}", p, e.getMessage());
        }
    }

    public Path resolve(String relativePath) {
        if (relativePath == null || relativePath.isBlank()) {
            throw new IllegalArgumentException("File path is empty.");
        }
        Path p = uploadRoot.resolve(relativePath).normalize();
        ensureInsideRoot(p);
        if (!Files.exists(p)) {
            throw new IllegalArgumentException("File not found on server.");
        }
        return p;
    }

    private void ensureInsideRoot(Path p) {
        if (!p.startsWith(uploadRoot)) {
            throw new IllegalArgumentException("Resolved path is outside upload root.");
        }
    }

    private String extractExtension(String filename) {
        if (filename == null) return null;
        int dot = filename.lastIndexOf('.');
        if (dot < 0 || dot == filename.length() - 1) return null;
        return filename.substring(dot).toLowerCase(Locale.ROOT);
    }
}