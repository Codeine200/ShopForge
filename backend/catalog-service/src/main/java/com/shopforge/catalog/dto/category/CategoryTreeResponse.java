package com.shopforge.catalog.dto.category;

import java.util.List;

public record CategoryTreeResponse(
        Long id,
        String name,
        String slug,
        List<CategoryTreeResponse> children
) {}