package com.shopforge.catalog.dto.product;

import java.math.BigDecimal;
import java.util.Set;

public record ProductListResponse(
        Long id,
        String name,
        String slug,
        BigDecimal price,
        String primaryImageUrl,
        Set<Long> categoryIds
) {}