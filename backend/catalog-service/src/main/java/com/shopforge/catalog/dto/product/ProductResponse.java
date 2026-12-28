package com.shopforge.catalog.dto.product;

import com.shopforge.catalog.enums.ProductStatus;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Set;

public record ProductResponse(

        Long id,

        String name,

        String slug,

        String description,

        BigDecimal price,

        ProductStatus status,

        Set<Long> categoryIds,

        Integer quantity,

        Instant createdAt,

        Instant updatedAt

) {
}