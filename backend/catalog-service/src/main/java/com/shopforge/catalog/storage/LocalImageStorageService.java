package com.shopforge.catalog.storage;

import com.shopforge.catalog.config.StorageProperties;
import com.shopforge.catalog.exception.ImageStorageException;
import jakarta.annotation.PostConstruct;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;

@Service
@ConditionalOnProperty(
        prefix = "storage",
        name = "provider",
        havingValue = "local"
)
public class LocalImageStorageService implements ImageStorage {
    private final Path storageLocation;
    @PostConstruct
    public void init() {
        try {
            Files.createDirectories(storageLocation);
        } catch (IOException e) {
            throw new ImageStorageException(
                    "Failed to initialize image storage", e
            );
        }
    }

    public LocalImageStorageService(StorageProperties storageProperties) {
        this.storageLocation = Path.of(
                storageProperties.productImages().location()
        ).toAbsolutePath().normalize();
    }

    @Override
    public String store(
            InputStream inputStream,
            String storageKey,
            String contentType
    ) {
        Path targetPath = resolveStoragePath(storageKey);

        try {
            Files.createDirectories(targetPath.getParent());
            Files.copy(inputStream, targetPath);

            return storageKey;

        } catch (IOException e) {
            try {
                Files.deleteIfExists(targetPath);
            } catch (IOException cleanupException) {
                e.addSuppressed(cleanupException);
            }

            throw new ImageStorageException("Failed to store image", e);
        }
    }

    @Override
    public void delete(String storageKey) {
        Path targetPath = resolveStoragePath(storageKey);

        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            throw new ImageStorageException("Failed to delete image", e);
        }
    }

    private Path resolveStoragePath(String storageKey) {
        if (storageKey == null || storageKey.isBlank()
                || Path.of(storageKey).isAbsolute()) {
            throw new IllegalArgumentException("Invalid storage key");
        }

        Path targetPath = storageLocation.resolve(storageKey).normalize();

        if (targetPath.equals(storageLocation)
                || !targetPath.startsWith(storageLocation)) {
            throw new IllegalArgumentException("Invalid storage key");
        }

        return targetPath;
    }

    @Override
    public InputStream load(String storageKey) {
        Path targetPath = resolveStoragePath(storageKey);

        try {
            return Files.newInputStream(targetPath);
        } catch (IOException e) {
            throw new ImageStorageException("Failed to load image", e);
        }
    }
}