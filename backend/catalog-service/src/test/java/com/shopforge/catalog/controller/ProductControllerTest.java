package com.shopforge.catalog.controller;

import com.shopforge.catalog.dto.product.ProductCreateRequest;
import com.shopforge.catalog.dto.product.ProductListResponse;
import com.shopforge.catalog.dto.product.ProductResponse;
import com.shopforge.catalog.dto.product.ProductSearchRequest;
import com.shopforge.catalog.dto.product.ProductUpdateRequest;
import com.shopforge.catalog.enums.ProductStatus;
import com.shopforge.catalog.exception.ResourceConflictException;
import com.shopforge.catalog.exception.ResourceNotFoundException;
import com.shopforge.catalog.service.ProductService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.List;
import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.patch;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;

@WebMvcTest(ProductController.class)
class ProductControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private ProductService productService;

    @Test
    void shouldReturnActiveProducts() throws Exception {
        when(productService.getProducts(
                any(ProductSearchRequest.class),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk());

        verify(productService).getProducts(
                argThat(request -> request.status() == ProductStatus.ACTIVE),
                any(Pageable.class)
        );
    }

    @Test
    void shouldPassSearchFiltersToService() throws Exception {
        when(productService.getProducts(
                any(ProductSearchRequest.class),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/products")
                        .param("categoryId", "5")
                        .param("name", "phone")
                        .param("minPrice", "100.00")
                        .param("maxPrice", "1000.00"))
                .andExpect(status().isOk());

        verify(productService).getProducts(
                argThat(request ->
                        request.categoryId().equals(5L)
                                && request.name().equals("phone")
                                && request.minPrice().compareTo(new BigDecimal("100.00")) == 0
                                && request.maxPrice().compareTo(new BigDecimal("1000.00")) == 0
                                && request.status() == ProductStatus.ACTIVE
                ),
                any(Pageable.class)
        );
    }

    @Test
    void shouldReturnBadRequestWhenMinPriceExceedsMaxPrice() throws Exception {
        mockMvc.perform(get("/api/v1/products")
                        .param("minPrice", "1000")
                        .param("maxPrice", "100"))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldPassPaginationAndSortingToService() throws Exception {
        when(productService.getProducts(
                any(ProductSearchRequest.class),
                any(Pageable.class)
        )).thenReturn(new PageImpl<>(List.of()));

        mockMvc.perform(get("/api/v1/products")
                        .param("page", "1")
                        .param("size", "5")
                        .param("sort", "price,asc"))
                .andExpect(status().isOk());

        verify(productService).getProducts(
                any(ProductSearchRequest.class),
                argThat(pageable ->
                        pageable.getPageNumber() == 1
                                && pageable.getPageSize() == 5
                                && pageable.getSort().getOrderFor("price").isAscending()
                )
        );
    }

    @Test
    void shouldReturnProductsWithPaginationMetadata() throws Exception {
        ProductListResponse product = new ProductListResponse(
                1L,
                "iPhone",
                "iphone",
                new BigDecimal("999.99"),
                "https://example.com/iphone.jpg",
                java.util.Set.of(1L, 2L)
        );

        Page<ProductListResponse> page = new PageImpl<>(
                List.of(product),
                org.springframework.data.domain.PageRequest.of(0, 20),
                1
        );

        when(productService.getProducts(
                any(ProductSearchRequest.class),
                any(Pageable.class)
        )).thenReturn(page);

        mockMvc.perform(get("/api/v1/products"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].id").value(1))
                .andExpect(jsonPath("$.content[0].name").value("iPhone"))
                .andExpect(jsonPath("$.content[0].slug").value("iphone"))
                .andExpect(jsonPath("$.content[0].price").value(999.99))
                .andExpect(jsonPath("$.content[0].primaryImageUrl")
                        .value("https://example.com/iphone.jpg"))
                .andExpect(jsonPath("$.content[0].categoryIds.length()").value(2))
                .andExpect(jsonPath("$.totalElements").value(1))
                .andExpect(jsonPath("$.totalPages").value(1));
    }

    @Test
    void shouldCreateProduct() throws Exception {
        ProductResponse response = new ProductResponse(
                1L,
                "iPhone 17",
                "iphone-17",
                "Apple smartphone",
                new BigDecimal("999.99"),
                ProductStatus.ACTIVE,
                Set.of(1L, 2L),
                10,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
        );

        when(productService.createProduct(any(ProductCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "price": 999.99,
                                "categoryIds": [1, 2],
                                "quantity": 10
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("iPhone 17"))
                .andExpect(jsonPath("$.slug").value("iphone-17"))
                .andExpect(jsonPath("$.price").value(999.99))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.quantity").value(10))
                .andExpect(jsonPath("$.categoryIds.length()").value(2));

        verify(productService).createProduct(
                argThat(request ->
                        request.name().equals("iPhone 17")
                                && request.description().equals("Apple smartphone")
                                && request.price().compareTo(new BigDecimal("999.99")) == 0
                                && request.categoryIds().equals(Set.of(1L, 2L))
                                && request.quantity() == 10
                )
        );
    }

    @Test
    void shouldReturnBadRequestWhenProductNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "   ",
                                "description": "Apple smartphone",
                                "price": 999.99,
                                "categoryIds": [1, 2],
                                "quantity": 10
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductNameExceedsMaxLength() throws Exception {
        String longName = "a".repeat(256);

        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "%s",
                                "description": "Apple smartphone",
                                "price": 999.99,
                                "categoryIds": [1, 2],
                                "quantity": 10
                            }
                            """.formatted(longName)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductPriceIsNegative() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "price": -10.00,
                                "categoryIds": [1, 2],
                                "quantity": 10
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductPriceHasMoreThanTwoDecimalPlaces() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "price": 999.999,
                                "categoryIds": [1, 2],
                                "quantity": 10
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenCategoryIdsAreEmpty() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "price": 999.99,
                                "categoryIds": [],
                                "quantity": 10
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductPriceIsNull() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "categoryIds": [1, 2],
                                "quantity": 10
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductQuantityIsNegative() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "price": 999.99,
                                "categoryIds": [1, 2],
                                "quantity": -1
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductQuantityIsNull() throws Exception {
        mockMvc.perform(post("/api/v1/products")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17",
                                "description": "Apple smartphone",
                                "price": 999.99,
                                "categoryIds": [1, 2]
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnProductBySlug() throws Exception {
        ProductResponse response = new ProductResponse(
                1L,
                "iPhone 17",
                "iphone-17",
                "Apple smartphone",
                new BigDecimal("999.99"),
                ProductStatus.ACTIVE,
                Set.of(1L, 2L),
                10,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
        );

        when(productService.getProductBySlug("iphone-17", ProductStatus.ACTIVE))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/products/iphone-17"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("iPhone 17"))
                .andExpect(jsonPath("$.slug").value("iphone-17"))
                .andExpect(jsonPath("$.price").value(999.99))
                .andExpect(jsonPath("$.status").value("ACTIVE"))
                .andExpect(jsonPath("$.quantity").value(10))
                .andExpect(jsonPath("$.categoryIds.length()").value(2));

        verify(productService).getProductBySlug("iphone-17", ProductStatus.ACTIVE);
    }

    @Test
    void shouldReturnNotFoundWhenProductDoesNotExist() throws Exception {
        when(productService.getProductBySlug("unknown-product", ProductStatus.ACTIVE))
                .thenThrow(new ResourceNotFoundException("Product not found"));

        mockMvc.perform(get("/api/v1/products/unknown-product"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Product not found"));

        verify(productService).getProductBySlug("unknown-product", ProductStatus.ACTIVE);
    }

    @Test
    void shouldUpdateProductStatus() throws Exception {
        ProductResponse response = new ProductResponse(
                1L,
                "iPhone 17",
                "iphone-17",
                "Apple smartphone",
                new BigDecimal("999.99"),
                ProductStatus.ACTIVE,
                Set.of(1L, 2L),
                10,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
        );

        when(productService.updateProductStatus(1L, ProductStatus.ACTIVE))
                .thenReturn(response);

        mockMvc.perform(patch("/api/v1/products/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "status": "ACTIVE"
                        }
                        """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("iPhone 17"))
                .andExpect(jsonPath("$.status").value("ACTIVE"));

        verify(productService).updateProductStatus(1L, ProductStatus.ACTIVE);
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingStatusOfNonExistingProduct() throws Exception {
        when(productService.updateProductStatus(999L, ProductStatus.ACTIVE))
                .thenThrow(new ResourceNotFoundException("Product not found"));

        mockMvc.perform(patch("/api/v1/products/999/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "status": "ACTIVE"
                        }
                        """))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Product not found"));

        verify(productService).updateProductStatus(999L, ProductStatus.ACTIVE);
    }

    @Test
    void shouldReturnBadRequestWhenProductStatusIsNull() throws Exception {
        mockMvc.perform(patch("/api/v1/products/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                        {
                            "status": null
                        }
                        """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldDeleteProduct() throws Exception {
        mockMvc.perform(delete("/api/v1/products/1"))
                .andExpect(status().isNoContent());

        verify(productService).deleteProduct(1L);
    }

    @Test
    void shouldReturnNotFoundWhenDeletingNonExistingProduct() throws Exception {
        doThrow(new ResourceNotFoundException("Product not found"))
                .when(productService).deleteProduct(999L);

        mockMvc.perform(delete("/api/v1/products/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Product not found"));

        verify(productService).deleteProduct(999L);
    }

    @Test
    void shouldUpdateProduct() throws Exception {
        ProductResponse response = new ProductResponse(
                1L,
                "iPhone 17 Pro",
                "iphone-17-pro",
                "Apple smartphone",
                new BigDecimal("1299.99"),
                ProductStatus.ACTIVE,
                Set.of(1L, 2L),
                15,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T11:00:00Z")
        );

        when(productService.updateProduct(
                any(Long.class),
                any(ProductUpdateRequest.class)
        )).thenReturn(response);

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("iPhone 17 Pro"))
                .andExpect(jsonPath("$.slug").value("iphone-17-pro"))
                .andExpect(jsonPath("$.price").value(1299.99))
                .andExpect(jsonPath("$.quantity").value(15))
                .andExpect(jsonPath("$.categoryIds.length()").value(2));

        verify(productService).updateProduct(
                org.mockito.ArgumentMatchers.eq(1L),
                argThat(request ->
                        request.name().equals("iPhone 17 Pro")
                                && request.description().equals("Apple smartphone")
                                && request.price().compareTo(new BigDecimal("1299.99")) == 0
                                && request.categoryIds().equals(Set.of(1L, 2L))
                                && request.quantity() == 15
                )
        );
    }

    @Test
    void shouldReturnNotFoundWhenUpdatingNonExistingProduct() throws Exception {
        when(productService.updateProduct(
                org.mockito.ArgumentMatchers.eq(999L),
                any(ProductUpdateRequest.class)
        )).thenThrow(new ResourceNotFoundException("Product not found"));

        mockMvc.perform(put("/api/v1/products/999")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Product not found"));

        verify(productService).updateProduct(
                org.mockito.ArgumentMatchers.eq(999L),
                any(ProductUpdateRequest.class)
        );
    }

    @Test
    void shouldReturnConflictWhenUpdatingProductWithQuantityLessThanReserved() throws Exception {
        when(productService.updateProduct(
                org.mockito.ArgumentMatchers.eq(1L),
                any(ProductUpdateRequest.class)
        )).thenThrow(new ResourceConflictException(
                "Quantity cannot be less than reserved quantity"
        ));

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2],
                                "quantity": 5
                            }
                            """))
                .andExpect(status().isConflict())
                .andExpect(content().string(""));

        verify(productService).updateProduct(
                org.mockito.ArgumentMatchers.eq(1L),
                any(ProductUpdateRequest.class)
        );
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductWithBlankName() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": " ",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductNameExceedsMaxLength() throws Exception {
        String longName = "a".repeat(256);

        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "%s",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """.formatted(longName)))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductPriceIsNegative() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": -10.00,
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductPriceHasMoreThanTwoDecimalPlaces() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.999,
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductCategoryIdsAreEmpty() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductPriceIsNull() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "categoryIds": [1, 2],
                                "quantity": 15
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductQuantityIsNegative() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2],
                                "quantity": -1
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenUpdatingProductQuantityIsNull() throws Exception {
        mockMvc.perform(put("/api/v1/products/1")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "iPhone 17 Pro",
                                "description": "Apple smartphone",
                                "price": 1299.99,
                                "categoryIds": [1, 2]
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }

    @Test
    void shouldReturnBadRequestWhenProductStatusIsInvalid() throws Exception {
        mockMvc.perform(patch("/api/v1/products/1/status")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "status": "UNKNOWN"
                            }
                            """))
                .andExpect(status().isBadRequest());

        verifyNoInteractions(productService);
    }
}