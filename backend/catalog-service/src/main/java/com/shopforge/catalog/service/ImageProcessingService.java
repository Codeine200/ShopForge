package com.shopforge.catalog.service;

import com.shopforge.catalog.storage.ImageVariants;

import java.io.InputStream;

public interface ImageProcessingService {

    ImageVariants process(InputStream inputStream);
}