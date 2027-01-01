package com.shopforge.catalog.service.impl;

import com.shopforge.catalog.exception.ImageStorageException;
import com.shopforge.catalog.service.ImageProcessingService;
import com.shopforge.catalog.service.ProductImageService;
import com.shopforge.catalog.storage.ImageStorage;
import com.shopforge.catalog.storage.ImageVariants;
import com.shopforge.catalog.storage.StoredImageVariants;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.util.UUID;

@Service
public class ProductImageServiceImpl implements ProductImageService {

    private final ImageProcessingService imageProcessingService;
    private final ImageStorage imageStorage;
    private static final int MAX_FILES_PER_REQUEST = 10;

    public ProductImageServiceImpl(
            ImageProcessingService imageProcessingService,
            ImageStorage imageStorage
    ) {
        this.imageProcessingService = imageProcessingService;
        this.imageStorage = imageStorage;
    }


    @Override
    public StoredImageVariants upload(Long productId, MultipartFile file) {
        if (file == null || file.isEmpty()) {
            throw new IllegalArgumentException("Image file is empty");
        }

        String imageId = UUID.randomUUID().toString();

        String baseKey = "products/" + productId + "/" + imageId + "/";

        String mediumKey = baseKey + "medium.webp";
        String thumbnailKey = baseKey + "thumbnail.webp";

        try {
            ImageVariants variants;

            try (InputStream inputStream = file.getInputStream()) {
                variants = imageProcessingService.process(inputStream);
            }

            imageStorage.store(
                    new ByteArrayInputStream(variants.medium()),
                    mediumKey,
                    "image/webp"
            );

            imageStorage.store(
                    new ByteArrayInputStream(variants.thumbnail()),
                    thumbnailKey,
                    "image/webp"
            );

            return new StoredImageVariants(mediumKey, thumbnailKey);

        } catch (IOException e) {
            throw new ImageStorageException(
                    "Failed to read uploaded image", e
            );
        } catch (RuntimeException e) {
            cleanup(mediumKey, e);
            cleanup(thumbnailKey, e);
            throw e;
        }
    }

    private void cleanup(String storageKey, RuntimeException originalException) {
        try {
            imageStorage.delete(storageKey);
        } catch (RuntimeException cleanupException) {
            originalException.addSuppressed(cleanupException);
        }
    }

}