package com.shopforge.catalog.service;

import com.shopforge.catalog.storage.StoredImageVariants;
import org.springframework.web.multipart.MultipartFile;

public interface ProductImageService {

    StoredImageVariants upload(Long productId, MultipartFile file);
}