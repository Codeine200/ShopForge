package com.shopforge.catalog.storage;
import java.io.InputStream;

public interface ImageStorage {

    String store(
            InputStream inputStream,
            String fileName,
            String contentType
    );

    void delete(String fileName);
}