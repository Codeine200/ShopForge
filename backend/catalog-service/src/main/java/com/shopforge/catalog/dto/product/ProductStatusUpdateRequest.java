package com.shopforge.catalog.dto.product;

import com.shopforge.catalog.enums.ProductStatus;
import jakarta.validation.constraints.NotNull;

public record ProductStatusUpdateRequest(

        @NotNull
        ProductStatus status

) {
}
