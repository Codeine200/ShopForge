package com.shopforge.catalog.mapper;

import com.shopforge.catalog.dto.product.ProductCreateRequest;
import com.shopforge.catalog.dto.product.ProductUpdateRequest;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.entity.ProductInventory;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.math.BigDecimal;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import com.shopforge.catalog.dto.product.ProductResponse;

import com.shopforge.catalog.dto.product.ProductListResponse;
import com.shopforge.catalog.entity.ProductImage;

import java.util.List;

class ProductMapperTest {

    private final ProductMapper productMapper =
            Mappers.getMapper(ProductMapper.class);

    @Test
    void shouldMapCreateRequestToEntity() {
        ProductCreateRequest request = new ProductCreateRequest(
                "iPhone 17",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L, 2L),
                10
        );

        Product product = productMapper.toEntity(request);

        assertNotNull(product);
        assertEquals("iPhone 17", product.getName());
        assertEquals("Apple smartphone", product.getDescription());
        assertEquals(new BigDecimal("999.99"), product.getPrice());

        assertNull(product.getId());
        assertNull(product.getSlug());
        assertEquals(
                com.shopforge.catalog.enums.ProductStatus.DRAFT,
                product.getStatus()
        );

        assertNull(product.getCreatedAt());
        assertNull(product.getUpdatedAt());

        assertTrue(product.getCategories().isEmpty());
        assertTrue(product.getImages().isEmpty());
        assertNull(product.getInventory());
    }

    @Test
    void shouldMapEntityToResponse() {
        Product product = new Product();
        product.setId(1L);
        product.setName("iPhone 17");
        product.setSlug("iphone-17");
        product.setDescription("Apple smartphone");
        product.setPrice(new BigDecimal("999.99"));

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(15);
        inventory.setQuantityReserved(5);

        product.setInventory(inventory);

        Category category1 = new Category();
        category1.setId(10L);

        Category category2 = new Category();
        category2.setId(20L);

        product.setCategories(Set.of(category1, category2));

        ProductResponse response = productMapper.toResponse(product);

        assertNotNull(response);

        assertEquals(1L, response.id());
        assertEquals("iPhone 17", response.name());
        assertEquals("iphone-17", response.slug());
        assertEquals("Apple smartphone", response.description());
        assertEquals(new BigDecimal("999.99"), response.price());

        assertEquals(Set.of(10L, 20L), response.categoryIds());
        assertEquals(10, response.quantity());
    }

    @Test
    void shouldUpdateOnlyAllowedFields() {
        Product product = new Product();
        product.setId(1L);
        product.setName("Old name");
        product.setSlug("old-name");
        product.setDescription("Old description");
        product.setPrice(new BigDecimal("100.00"));

        Category category = new Category();
        category.setId(10L);
        product.setCategories(Set.of(category));

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(20);
        inventory.setQuantityReserved(5);
        product.setInventory(inventory);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "New name",
                "New description",
                new BigDecimal("200.00"),
                Set.of(20L),
                100
        );

        productMapper.updateEntity(request, product);

        assertEquals(1L, product.getId());
        assertEquals("New name", product.getName());
        assertEquals("old-name", product.getSlug());
        assertEquals("New description", product.getDescription());
        assertEquals(new BigDecimal("200.00"), product.getPrice());

        assertEquals(Set.of(category), product.getCategories());
        assertSame(inventory, product.getInventory());
        assertEquals(20, product.getInventory().getQuantityOnHand());
        assertEquals(5, product.getInventory().getQuantityReserved());
    }

    @Test
    void shouldMapEntityToListResponse() {
        Product product = new Product();
        product.setId(1L);
        product.setName("iPhone 17");
        product.setSlug("iphone-17");
        product.setPrice(new BigDecimal("999.99"));

        Category category1 = new Category();
        category1.setId(10L);

        Category category2 = new Category();
        category2.setId(20L);

        product.setCategories(Set.of(category1, category2));

        ProductImage image1 = new ProductImage();
        image1.setImageUrl("/images/iphone-17-1.jpg");
        image1.setPrimary(false);

        ProductImage image2 = new ProductImage();
        image2.setImageUrl("/images/iphone-17-main.jpg");
        image2.setPrimary(true);

        ProductImage image3 = new ProductImage();
        image3.setImageUrl("/images/iphone-17-3.jpg");
        image3.setPrimary(false);

        product.setImages(List.of(image1, image2, image3));

        ProductListResponse response = productMapper.toListResponse(product);

        assertNotNull(response);

        assertEquals(1L, response.id());
        assertEquals("iPhone 17", response.name());
        assertEquals("iphone-17", response.slug());
        assertEquals(new BigDecimal("999.99"), response.price());

        assertEquals(
                "/images/iphone-17-main.jpg",
                response.primaryImageUrl()
        );

        assertEquals(Set.of(10L, 20L), response.categoryIds());
    }

    @Test
    void shouldReturnNullWhenPrimaryImageDoesNotExist() {
        Product product = new Product();

        ProductImage image = new ProductImage();
        image.setImageUrl("/images/iphone-17.jpg");
        image.setPrimary(false);

        product.setImages(List.of(image));

        ProductListResponse response = productMapper.toListResponse(product);

        assertNotNull(response);
        assertNull(response.primaryImageUrl());
    }

    @Test
    void shouldMapCategoryToId() {
        Category category = new Category();
        category.setId(123L);

        Long result = productMapper.map(category);

        assertEquals(123L, result);
    }

    @Test
    void shouldReturnNullWhenImagesAreEmpty() {
        Product product = new Product();
        product.setImages(List.of());

        String result = productMapper.getPrimaryImageUrl(product);

        assertNull(result);
    }
}