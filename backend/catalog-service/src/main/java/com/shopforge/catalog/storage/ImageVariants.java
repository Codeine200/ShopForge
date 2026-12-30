package com.shopforge.catalog.storage;

public record ImageVariants(
        byte[] medium,
        byte[] thumbnail
) {}