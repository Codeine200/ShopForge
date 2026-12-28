package com.shopforge.catalog.config;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;

@ConfigurationProperties(prefix = "storage")
public record StorageProperties(
        @NotBlank
        @Pattern(regexp = "local|s3")
        String provider,
        ProductImages productImages
) {
    public record ProductImages(
            String location,
            Processing processing
    ) {}

    public record Processing(
            String format,
            int quality,
            Variants variants
    ) {}

    public record Variants(
            ImageSize main,
            ImageSize thumbnail
    ) {}

    public record ImageSize(
            int width,
            int height
    ) {}
}