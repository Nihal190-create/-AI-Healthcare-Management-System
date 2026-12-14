package com.healthcare.healthcaremanagement.service;

import com.healthcare.healthcaremanagement.config.StorageProperties;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class FileStorageServiceTest {

    @Test
    void storesValidPng(@TempDir Path tmp) throws Exception {
        StorageProperties props = new StorageProperties();
        props.setDir(tmp.toString());
        FileStorageService svc = new FileStorageService(props);

        byte[] png = new byte[]{
                (byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A,
                0, 0, 0, 0, 0
        };
        MockMultipartFile f = new MockMultipartFile(
                "file", "scan.png", "image/png", png);

        String rel = svc.store(f, "medical-images");
        assertTrue(rel.startsWith("medical-images/"));
        assertTrue(rel.endsWith(".png"));
        assertTrue(Files.exists(tmp.resolve(rel)));
    }

    @Test
    void rejectsOversize(@TempDir Path tmp) {
        StorageProperties props = new StorageProperties();
        props.setDir(tmp.toString());
        props.setMaxBytes(10);
        FileStorageService svc = new FileStorageService(props);

        byte[] big = new byte[100];
        MockMultipartFile f = new MockMultipartFile(
                "file", "big.jpg", "image/jpeg", big);

        IllegalArgumentException ex = assertThrows(IllegalArgumentException.class,
                () -> svc.store(f, "medical-images"));
        assertTrue(ex.getMessage().toLowerCase().contains("too large"));
    }

    @Test
    void rejectsWrongContentType(@TempDir Path tmp) {
        StorageProperties props = new StorageProperties();
        props.setDir(tmp.toString());
        FileStorageService svc = new FileStorageService(props);

        MockMultipartFile f = new MockMultipartFile(
                "file", "x.png", "application/pdf", new byte[8]);

        assertThrows(IllegalArgumentException.class,
                () -> svc.store(f, "medical-images"));
    }

    @Test
    void rejectsBadExtension(@TempDir Path tmp) {
        StorageProperties props = new StorageProperties();
        props.setDir(tmp.toString());
        FileStorageService svc = new FileStorageService(props);

        MockMultipartFile f = new MockMultipartFile(
                "file", "evil.exe", "image/png", new byte[8]);

        assertThrows(IllegalArgumentException.class,
                () -> svc.store(f, "medical-images"));
    }

    @Test
    void rejectsPathTraversal(@TempDir Path tmp) throws Exception {
        StorageProperties props = new StorageProperties();
        props.setDir(tmp.toString());
        FileStorageService svc = new FileStorageService(props);

        byte[] png = new byte[]{(byte) 0x89, 'P', 'N', 'G', 0, 0, 0};
        MockMultipartFile f = new MockMultipartFile(
                "file", "a.png", "image/png", png);

        // Store with a safe subfolder first, then attempt resolve outside root
        svc.store(f, "medical-images");

        assertThrows(IllegalArgumentException.class,
                () -> svc.resolve("../etc/passwd"));
    }
}