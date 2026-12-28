package com.shopforge.catalog.validation;

import com.shopforge.catalog.dto.product.ProductSearchRequest;
import jakarta.validation.ConstraintValidator;
import jakarta.validation.ConstraintValidatorContext;

public class PriceRangeValidator
        implements ConstraintValidator<ValidPriceRange, ProductSearchRequest> {

    @Override
    public boolean isValid(
            ProductSearchRequest request,
            ConstraintValidatorContext context
    ) {
        if (request == null
                || request.minPrice() == null
                || request.maxPrice() == null) {
            return true;
        }

        return request.minPrice().compareTo(request.maxPrice()) <= 0;
    }
}