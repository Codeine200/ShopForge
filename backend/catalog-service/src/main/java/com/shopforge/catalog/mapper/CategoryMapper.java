package com.shopforge.catalog.mapper;

import com.shopforge.catalog.dto.category.CategoryCreateRequest;
import com.shopforge.catalog.dto.category.CategoryResponse;
import com.shopforge.catalog.entity.Category;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;

import com.shopforge.catalog.dto.category.CategoryUpdateRequest;
import org.mapstruct.MappingTarget;

@Mapper(componentModel = "spring")
public interface CategoryMapper {

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "children", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    Category toEntity(CategoryCreateRequest request);

    @Mapping(target = "id", ignore = true)
    @Mapping(target = "slug", ignore = true)
    @Mapping(target = "parent", ignore = true)
    @Mapping(target = "children", ignore = true)
    @Mapping(target = "products", ignore = true)
    @Mapping(target = "createdAt", ignore = true)
    @Mapping(target = "updatedAt", ignore = true)
    void updateEntity(CategoryUpdateRequest request, @MappingTarget Category category);

    @Mapping(target = "parentId", source = "parent.id")
    CategoryResponse toResponse(Category category);
}