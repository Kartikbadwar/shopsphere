package com.shop.ecommerce.service;

import com.shop.ecommerce.exception.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.springframework.mock.web.MockMultipartFile;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class StorageServiceTest {

    @TempDir Path dir;

    private static final byte[] PNG = {(byte) 0x89, 'P', 'N', 'G', 0x0D, 0x0A, 0x1A, 0x0A, 0, 0, 0, 0};
    private static final byte[] JPG = {(byte) 0xFF, (byte) 0xD8, (byte) 0xFF, (byte) 0xE0, 0, 0, 0, 0, 0, 0, 0, 0};

    @Test
    void savesARealPngUnderARandomName() throws Exception {
        StorageService storage = new StorageService(dir.toString());

        String url = storage.store(new MockMultipartFile("file", "../../evil-name.png", "image/png", PNG));

        assertTrue(url.startsWith("/uploads/"));
        assertTrue(url.endsWith(".png"));
        assertFalse(url.contains("evil"));
        assertTrue(Files.exists(dir.resolve(url.substring("/uploads/".length()))));
    }

    @Test
    void usesTheRealTypeNotTheFileName() {
        StorageService storage = new StorageService(dir.toString());
        String url = storage.store(new MockMultipartFile("file", "photo.png", "image/png", JPG));
        assertTrue(url.endsWith(".jpg"));
    }

    @Test
    void rejectsNonImagesEvenIfNamedLikeImages() {
        StorageService storage = new StorageService(dir.toString());
        byte[] html = "<script>alert(1)</script>".getBytes();
        assertThrows(BadRequestException.class,
                () -> storage.store(new MockMultipartFile("file", "x.png", "image/png", html)));
    }

}
