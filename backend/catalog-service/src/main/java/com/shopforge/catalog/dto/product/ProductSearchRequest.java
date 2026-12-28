package com.shopforge.catalog.dto.product;

import com.shopforge.catalog.enums.ProductStatus;
import com.shopforge.catalog.validation.ValidPriceRange;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.PositiveOrZero;
import jakarta.validation.constraints.Size;

import java.math.BigDecimal;

@ValidPriceRange
public record ProductSearchRequest(

        @PositiveOrZero
        Long categoryId,

        @Size(max = 255)
        String name,

        @DecimalMin("0.00")
        BigDecimal minPrice,

        @DecimalMin("0.00")
        BigDecimal maxPrice,

        ProductStatus status

) {}