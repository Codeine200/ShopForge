package com.shopforge.catalog.dto.category;

import java.time.Instant;

public record CategoryResponse(

        Long id,
        String name,
        String slug,
        String description,
        Long parentId,
        Instant createdAt,
        Instant updatedAt

) {
}