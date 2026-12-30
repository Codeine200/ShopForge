package com.shopforge.catalog.mapper;

import com.shopforge.catalog.dto.product.ProductCreateRequest;
import com.shopforge.catalog.dto.product.ProductListResponse;
import com.shopforge.catalog.dto.product.ProductResponse;
import com.shopforge.catalog.dto.product.ProductUpdateRequest;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.Product;
import org.mapstruct.BeanMapping;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import com.shopforge.catalog.entity.ProductImage;
import org.mapstruct.MappingTarget;


@Mapper(componentModel = "spring")
public interface ProductMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "status", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    @Mapping(target = "categories", ignore = true)
    @Mapping(target = "images", ignore = true)
    @Mapping(target = "inventory", ignore = true)
    Product toEntity(ProductCreateRequest request);

    @Mapping(target = "categoryIds", source = "categories")
    @Mapping(target = "quantity", source = "inventory.available")
    ProductResponse toResponse(Product product);

    default Long map(Category category) {
        return category.getId();
    }

    @Mapping(
            target = "primaryImageUrl",
            expression = "java(getPrimaryImageUrl(product))"
    )
    @Mapping(target = "categoryIds", source = "categories")
    ProductListResponse toListResponse(Product product);

    @BeanMapping(ignoreByDefault = true)
    @Mapping(target = "name", source = "name")
    @Mapping(target = "description", source = "description")
    @Mapping(target = "price", source = "price")
    void updateEntity(
            ProductUpdateRequest request,
            @MappingTarget Product product
    );

    default String getPrimaryImageUrl(Product product) {
        return product.getImages().stream()
                .filter(ProductImage::isPrimary)
                .map(ProductImage::getMediumKey)
                .findFirst()
                .orElse(null);
    }
}