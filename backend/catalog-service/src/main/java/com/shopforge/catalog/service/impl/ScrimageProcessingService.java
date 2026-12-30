package com.shopforge.catalog.service.impl;

import com.shopforge.catalog.config.StorageProperties;
import com.shopforge.catalog.exception.ImageStorageException;
import com.shopforge.catalog.service.ImageProcessingService;
import com.shopforge.catalog.storage.ImageVariants;
import com.sksamuel.scrimage.ImmutableImage;
import org.springframework.stereotype.Service;

import java.io.IOException;
import java.io.InputStream;

import javax.imageio.ImageIO;
import javax.imageio.ImageReader;
import javax.imageio.stream.ImageInputStream;
import java.io.ByteArrayInputStream;
import java.util.Iterator;
import com.sksamuel.scrimage.webp.WebpWriter;

@Service
public class ScrimageProcessingService implements ImageProcessingService {

    private final StorageProperties storageProperties;
    private final long maxFileSize;

    public ScrimageProcessingService(StorageProperties storageProperties) {
        this.storageProperties = storageProperties;
        this.maxFileSize = storageProperties.productImages().maxFileSize();
    }

    @Override
    public ImageVariants process(InputStream inputStream) {
        byte[] imageBytes = readImage(inputStream);

        validateFormat(imageBytes);
        validateDimensions(imageBytes);

        ImmutableImage image = decodeImage(imageBytes);

        var processing = storageProperties
                .productImages()
                .processing();

        ImmutableImage mediumImage = resize(
                image,
                processing.variants().medium()
        );

        ImmutableImage thumbnailImage = resize(
                image,
                processing.variants().thumbnail()
        );

        byte[] medium = encodeWebp(mediumImage);
        byte[] thumbnail = encodeWebp(thumbnailImage);

        return new ImageVariants(medium, thumbnail);
    }

    private byte[] readImage(InputStream inputStream) {
        try {
            byte[] bytes = inputStream.readNBytes((int) maxFileSize + 1);

            if (bytes.length > maxFileSize) {
                throw new IllegalArgumentException("Image file is too large");
            }

            if (bytes.length == 0) {
                throw new IllegalArgumentException("Image file is empty");
            }

            return bytes;
        } catch (IOException e) {
            throw new ImageStorageException("Failed to read image", e);
        }
    }

    private ImmutableImage decodeImage(byte[] imageBytes) {
        try {
            return ImmutableImage.loader().fromBytes(imageBytes);
        } catch (IOException | RuntimeException e) {
            throw new IllegalArgumentException("Invalid or unsupported image", e);
        }
    }

    private void validateFormat(byte[] imageBytes) {
        boolean jpeg = imageBytes.length >= 3
                && (imageBytes[0] & 0xFF) == 0xFF
                && (imageBytes[1] & 0xFF) == 0xD8
                && (imageBytes[2] & 0xFF) == 0xFF;

        boolean png = imageBytes.length >= 8
                && (imageBytes[0] & 0xFF) == 0x89
                && (imageBytes[1] & 0xFF) == 0x50
                && (imageBytes[2] & 0xFF) == 0x4E
                && (imageBytes[3] & 0xFF) == 0x47
                && (imageBytes[4] & 0xFF) == 0x0D
                && (imageBytes[5] & 0xFF) == 0x0A
                && (imageBytes[6] & 0xFF) == 0x1A
                && (imageBytes[7] & 0xFF) == 0x0A;

        boolean webp = imageBytes.length >= 12
                && (imageBytes[0] & 0xFF) == 0x52
                && (imageBytes[1] & 0xFF) == 0x49
                && (imageBytes[2] & 0xFF) == 0x46
                && (imageBytes[3] & 0xFF) == 0x46
                && (imageBytes[8] & 0xFF) == 0x57
                && (imageBytes[9] & 0xFF) == 0x45
                && (imageBytes[10] & 0xFF) == 0x42
                && (imageBytes[11] & 0xFF) == 0x50;

        if (!jpeg && !png && !webp) {
            throw new IllegalArgumentException("Unsupported image format");
        }
    }

    private void validateDimensions(byte[] imageBytes) {
        ImageIO.scanForPlugins();

        try (ImageInputStream imageInput =
                     ImageIO.createImageInputStream(
                             new ByteArrayInputStream(imageBytes)
                     )) {

            if (imageInput == null) {
                throw new IllegalArgumentException("Invalid image");
            }

            Iterator<ImageReader> readers =
                    ImageIO.getImageReaders(imageInput);

            if (!readers.hasNext()) {
                throw new IllegalArgumentException("Unsupported image format");
            }

            ImageReader reader = readers.next();

            try {
                reader.setInput(imageInput);

                int width = reader.getWidth(0);
                int height = reader.getHeight(0);

                long pixels = (long) width * height;

                if (width > storageProperties.productImages().maxWidth()
                        || height > storageProperties.productImages().maxHeight()
                        || pixels > storageProperties.productImages().maxPixels()) {
                    throw new IllegalArgumentException(
                            "Image dimensions exceed allowed limits"
                    );
                }

            } finally {
                reader.dispose();
            }

        } catch (IOException e) {
            throw new IllegalArgumentException("Invalid image", e);
        }
    }

    private ImmutableImage resize(
            ImmutableImage image,
            StorageProperties.ImageSize targetSize
    ) {
        return image.bound(
                targetSize.width(),
                targetSize.height()
        );
    }

    private byte[] encodeWebp(ImmutableImage image) {
        int quality = storageProperties
                .productImages()
                .processing()
                .quality();

        WebpWriter writer = new WebpWriter().withQ(quality);

        try {
            return image.bytes(writer);
        } catch (IOException e) {
            throw new ImageStorageException("Failed to encode image to WebP", e);
        }
    }
}