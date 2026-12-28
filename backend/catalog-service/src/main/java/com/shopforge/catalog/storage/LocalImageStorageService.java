package com.shopforge.catalog.storage;

import com.shopforge.catalog.config.StorageProperties;
import com.shopforge.catalog.exception.ImageStorageException;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.stereotype.Service;

import java.io.InputStream;
import java.nio.file.Path;
import jakarta.annotation.PostConstruct;
import java.io.IOException;
import java.nio.file.Files;
import java.util.UUID;

@Service
@ConditionalOnProperty(
        prefix = "storage",
        name = "provider",
        havingValue = "local"
)
public class LocalImageStorageService implements ImageStorage {
    private final Path storageLocation;
    @PostConstruct
    public void init() throws IOException {
        Files.createDirectories(storageLocation);
    }

    public LocalImageStorageService(StorageProperties storageProperties) {
        this.storageLocation = Path.of(
                storageProperties.productImages().location()
        ).toAbsolutePath().normalize();
    }

    @Override
    public String store(InputStream inputStream, String fileName, String contentType) {
        String uniqueFileName = UUID.randomUUID() + ".webp";

        Path targetPath = storageLocation.resolve(uniqueFileName);

        try {
            Files.copy(inputStream, targetPath);
        } catch (IOException e) {
            throw new ImageStorageException("Failed to store image", e);
        }

        return uniqueFileName;
    }

    @Override
    public void delete(String fileName) {
        Path targetPath = storageLocation.resolve(fileName).normalize();

        if (targetPath.equals(storageLocation)
                || !targetPath.startsWith(storageLocation)) {
            throw new IllegalArgumentException("Invalid file name");
        }

        try {
            Files.deleteIfExists(targetPath);
        } catch (IOException e) {
            throw new ImageStorageException("Failed to delete image", e);
        }
    }
}