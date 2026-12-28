package com.shopforge.catalog.dto.category;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

public record CategoryCreateRequest(

        @NotBlank
        @Size(max = 255)
        String name,

        String description,

        Long parentId

) {
}