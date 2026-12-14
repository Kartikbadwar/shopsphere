package com.shop.ecommerce.controller;

import com.shop.ecommerce.service.StorageService;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.MediaType;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.multipart.MultipartFile;

@Tag(name = "Uploads")
@RestController
@RequestMapping("/api/seller/uploads") // /api/seller/** is already restricted to ADMIN and SELLER
@RequiredArgsConstructor
public class UploadController {

    public record UploadResponse(String url) {
    }

    private final StorageService storageService;

    /** multipart/form-data with a "file" part. Put the returned url into the product's imageUrl. */
    @PostMapping(consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    public UploadResponse upload(@RequestParam("file") MultipartFile file) {
        return new UploadResponse(storageService.store(file));
    }
}
