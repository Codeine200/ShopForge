package com.shopforge.catalog.storage;

import java.io.InputStream;

public interface ImageStorage {

    String store(
            InputStream inputStream,
            String storageKey,
            String contentType
    );

    InputStream load(String storageKey);

    void delete(String storageKey);
}