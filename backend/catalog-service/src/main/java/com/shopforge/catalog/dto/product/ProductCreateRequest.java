package com.shopforge.catalog.dto.product;

import jakarta.validation.constraints.*;

import java.math.BigDecimal;
import java.util.Set;

public record ProductCreateRequest(

        @NotBlank
        @Size(max = 255)
        String name,

        String description,

        @NotNull
        @DecimalMin("0.00")
        @Digits(integer = 10, fraction = 2)
        BigDecimal price,

        @NotEmpty
        Set<Long> categoryIds,

        @NotNull
        @PositiveOrZero
        Integer quantity

) {
}