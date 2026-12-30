package com.shopforge.catalog.mapper;

import com.shopforge.catalog.dto.category.CategoryCreateRequest;
import com.shopforge.catalog.dto.category.CategoryResponse;
import com.shopforge.catalog.dto.category.CategoryUpdateRequest;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.Product;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;

import static org.junit.jupiter.api.Assertions.*;

class CategoryMapperTest {

    private final CategoryMapper categoryMapper =
            Mappers.getMapper(CategoryMapper.class);

    @Test
    void shouldMapCreateRequestToEntity() {
        CategoryCreateRequest request = new CategoryCreateRequest(
                "Smartphones",
                "Mobile phones",
                10L
        );

        Category category = categoryMapper.toEntity(request);

        assertNotNull(category);
        assertEquals("Smartphones", category.getName());
        assertEquals("Mobile phones", category.getDescription());

        assertNull(category.getId());
        assertNull(category.getSlug());
        assertNull(category.getParent());
        assertNull(category.getCreatedAt());
        assertNull(category.getUpdatedAt());

        assertTrue(category.getChildren().isEmpty());
        assertTrue(category.getProducts().isEmpty());
    }

    @Test
    void shouldUpdateOnlyAllowedFields() {
        Category category = new Category();
        category.setId(1L);
        category.setName("Old name");
        category.setSlug("old-name");
        category.setDescription("Old description");

        Category parent = new Category();
        parent.setId(10L);
        category.setParent(parent);

        Category child = new Category();
        child.setId(20L);
        category.addChild(child);

        Instant createdAt = Instant.parse("2025-01-01T10:00:00Z");
        Instant updatedAt = Instant.parse("2025-02-01T10:00:00Z");

        category.setCreatedAt(createdAt);
        category.setUpdatedAt(updatedAt);

        Product product = new Product();
        product.setId(100L);
        category.getProducts().add(product);

        CategoryUpdateRequest request = new CategoryUpdateRequest(
                "New name",
                "New description",
                30L
        );

        categoryMapper.updateEntity(request, category);

        assertEquals(1L, category.getId());
        assertEquals("New name", category.getName());
        assertEquals("old-name", category.getSlug());
        assertEquals("New description", category.getDescription());

        assertSame(parent, category.getParent());
        assertEquals(1, category.getChildren().size());
        assertSame(child, category.getChildren().get(0));

        assertEquals(createdAt, category.getCreatedAt());
        assertEquals(updatedAt, category.getUpdatedAt());

        assertTrue(category.getProducts().contains(product));
    }

    @Test
    void shouldMapEntityToResponse() {
        Category parent = new Category();
        parent.setId(10L);
        parent.setName("Electronics");

        Category category = new Category();
        category.setId(20L);
        category.setName("Smartphones");
        category.setSlug("smartphones");
        category.setDescription("Mobile phones");
        category.setParent(parent);

        CategoryResponse response = categoryMapper.toResponse(category);

        assertNotNull(response);
        assertEquals(20L, response.id());
        assertEquals("Smartphones", response.name());
        assertEquals("smartphones", response.slug());
        assertEquals("Mobile phones", response.description());
        assertEquals(10L, response.parentId());
    }

    @Test
    void shouldMapEntityWithoutParentToResponse() {
        Category category = new Category();
        category.setId(20L);
        category.setName("Electronics");
        category.setSlug("electronics");
        category.setDescription("Electronic devices");

        CategoryResponse response = categoryMapper.toResponse(category);

        assertNotNull(response);
        assertEquals(20L, response.id());
        assertEquals("Electronics", response.name());
        assertNull(response.parentId());
    }
}