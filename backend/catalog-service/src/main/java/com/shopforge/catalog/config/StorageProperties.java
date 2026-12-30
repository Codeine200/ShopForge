package com.shopforge.catalog.config;

import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.validation.annotation.Validated;

@Validated
@ConfigurationProperties(prefix = "storage")
public record StorageProperties(
        @NotBlank
        @Pattern(regexp = "local|s3")
        String provider,
        @Valid
        @NotNull
        ProductImages productImages

) {
    public record ProductImages(
            @NotBlank
            String location,

            @Min(1)
            long maxFileSize,

            @Min(1)
            int maxWidth,

            @Min(1)
            int maxHeight,

            @Min(1)
            long maxPixels,

            @NotNull
            @Valid
            Processing processing
    ) {}

    public record Processing(
            @NotBlank
            @Pattern(regexp = "webp")
            String format,

            @Min(1)
            @Max(100)
            int quality,

            @NotNull
            @Valid
            Variants variants
    ) {}

    public record Variants(
            @NotNull
            @Valid
            ImageSize medium,

            @NotNull
            @Valid
            ImageSize thumbnail
    ) {}

    public record ImageSize(
            @Min(1)
            @Max(4096)
            int width,

            @Min(1)
            @Max(4096)
            int height
    ) {}
}