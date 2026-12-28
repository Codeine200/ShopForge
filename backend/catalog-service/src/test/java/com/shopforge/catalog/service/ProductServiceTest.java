package com.shopforge.catalog.service;

import com.shopforge.catalog.exception.ResourceNotFoundException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.shopforge.catalog.mapper.ProductMapper;
import com.shopforge.catalog.repository.CategoryRepository;
import com.shopforge.catalog.repository.ProductRepository;
import com.shopforge.catalog.util.SlugGenerator;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import static org.mockito.Mockito.*;

import com.shopforge.catalog.dto.product.ProductListResponse;
import com.shopforge.catalog.dto.product.ProductSearchRequest;
import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.enums.ProductStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.shopforge.catalog.dto.product.ProductCreateRequest;
import com.shopforge.catalog.dto.product.ProductResponse;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.ProductInventory;

import java.util.Set;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.times;

import org.mockito.ArgumentCaptor;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.Mockito.*;
import static org.mockito.ArgumentMatchers.any;

import java.util.Set;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private ProductMapper productMapper;

    @Mock
    private SlugGenerator slugGenerator;

    @InjectMocks
    private ProductService productService;

    @Test
    void shouldGetProducts() {
        ProductSearchRequest request = new ProductSearchRequest(
                5L,
                "phone",
                new BigDecimal("100.00"),
                new BigDecimal("1000.00"),
                ProductStatus.ACTIVE
        );

        var pageable = PageRequest.of(0, 20);

        Product product = new Product();

        ProductListResponse response = new ProductListResponse(
                1L,
                "iPhone",
                "iphone",
                new BigDecimal("999.99"),
                null,
                java.util.Set.of(5L)
        );

        Page<Product> productPage = new PageImpl<>(List.of(product));

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(productPage);

        when(productMapper.toListResponse(product)).thenReturn(response);

        Page<ProductListResponse> result = productService.getProducts(request, pageable);

        assertEquals(1, result.getTotalElements());
        assertEquals("iPhone", result.getContent().getFirst().name());

        verify(productRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verify(productMapper).toListResponse(product);
    }

    @Test
    void shouldReturnEmptyPageWhenNoProductsFound() {
        ProductSearchRequest request = new ProductSearchRequest(
                null,
                null,
                null,
                null,
                ProductStatus.ACTIVE
        );

        var pageable = PageRequest.of(0, 20);

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(Page.empty(pageable));

        Page<ProductListResponse> result =
                productService.getProducts(request, pageable);

        assertEquals(0, result.getTotalElements());
        assertEquals(0, result.getContent().size());

        verify(productRepository).findAll(
                any(Specification.class),
                eq(pageable)
        );

        verifyNoInteractions(productMapper);
    }

    @Test
    void shouldCreateProduct() {
        Category category = new Category();
        category.setId(1L);
        category.setName("Electronics");

        ProductCreateRequest request = new ProductCreateRequest(
                "iPhone",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        Product mappedProduct = new Product();
        mappedProduct.setName("iPhone");
        mappedProduct.setDescription("Apple smartphone");
        mappedProduct.setPrice(new BigDecimal("999.99"));

        when(productMapper.toEntity(request)).thenReturn(mappedProduct);

        when(slugGenerator.generate("iPhone")).thenReturn("iphone");
        when(productRepository.existsBySlug("iphone")).thenReturn(false);
        when(categoryRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse expectedResponse = new ProductResponse(
                1L,
                "iPhone",
                "iphone",
                "Apple smartphone",
                new BigDecimal("999.99"),
                ProductStatus.DRAFT,
                Set.of(1L),
                10,
                null,
                null
        );

        when(productMapper.toResponse(mappedProduct))
                .thenReturn(expectedResponse);

        // Act
        ProductResponse result = productService.createProduct(request);

        assertEquals("iPhone", result.name());
        assertEquals("iphone", result.slug());

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());

        Product savedProduct = captor.getValue();

        assertTrue(savedProduct.getCategories().contains(category));
        assertTrue(category.getProducts().contains(savedProduct));
        assertEquals("iphone", savedProduct.getSlug());
        assertEquals(ProductStatus.DRAFT, savedProduct.getStatus());

        assertTrue(savedProduct.getCategories().contains(category));
        assertTrue(category.getProducts().contains(savedProduct));

        ProductInventory inventory = savedProduct.getInventory();

        assertNotNull(inventory);
        assertSame(savedProduct, inventory.getProduct());
        assertEquals(10, inventory.getQuantityOnHand());
        assertEquals(0, inventory.getQuantityReserved());
        assertEquals(10, inventory.getAvailable());

        verify(categoryRepository).findAllById(Set.of(1L));
        verify(productMapper).toResponse(savedProduct);

        verify(slugGenerator).generate("iPhone");
        verify(productRepository).existsBySlug("iphone");
        verify(productRepository).save(savedProduct);

        verify(categoryRepository).findAllById(Set.of(1L));
        verify(productMapper).toEntity(request);
        verify(productMapper).toResponse(savedProduct);
    }

    @Test
    void shouldGenerateUniqueSlugWhenBaseSlugAlreadyExists() {
        ProductCreateRequest request = new ProductCreateRequest(
                "iPhone",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        Product product = new Product();

        when(productMapper.toEntity(request)).thenReturn(product);
        when(slugGenerator.generate("iPhone")).thenReturn("iphone");

        when(productRepository.existsBySlug("iphone")).thenReturn(true);
        when(productRepository.existsBySlug("iphone-2")).thenReturn(false);

        Category category = new Category();
        category.setId(1L);

        when(categoryRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(productMapper.toResponse(any(Product.class)))
                .thenReturn(null);

        productService.createProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());

        assertEquals("iphone-2", captor.getValue().getSlug());

        verify(productRepository).existsBySlug("iphone");
        verify(productRepository).existsBySlug("iphone-2");
    }

    @Test
    void shouldThrowExceptionWhenCategoryNotFound() {
        ProductCreateRequest request = new ProductCreateRequest(
                "iPhone",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L, 2L),
                10
        );

        Product product = new Product();

        when(productMapper.toEntity(request)).thenReturn(product);
        when(slugGenerator.generate("iPhone")).thenReturn("iphone");
        when(productRepository.existsBySlug("iphone")).thenReturn(false);

        Category category = new Category();
        category.setId(1L);

        when(categoryRepository.findAllById(Set.of(1L, 2L)))
                .thenReturn(List.of(category));

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.createProduct(request)
        );

        verify(categoryRepository).findAllById(Set.of(1L, 2L));
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldAssignMultipleCategoriesToProduct() {
        ProductCreateRequest request = new ProductCreateRequest(
                "iPhone",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L, 2L),
                10
        );

        Product product = new Product();
        when(productMapper.toEntity(request)).thenReturn(product);

        when(slugGenerator.generate("iPhone")).thenReturn("iphone");
        when(productRepository.existsBySlug("iphone")).thenReturn(false);

        Category firstCategory = new Category();
        firstCategory.setId(1L);

        Category secondCategory = new Category();
        secondCategory.setId(2L);

        when(categoryRepository.findAllById(Set.of(1L, 2L)))
                .thenReturn(List.of(firstCategory, secondCategory));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        when(productMapper.toResponse(any(Product.class))).thenReturn(null);

        productService.createProduct(request);

        ArgumentCaptor<Product> captor = ArgumentCaptor.forClass(Product.class);
        verify(productRepository).save(captor.capture());

        Product savedProduct = captor.getValue();

        assertEquals(2, savedProduct.getCategories().size());
        assertTrue(savedProduct.getCategories().contains(firstCategory));
        assertTrue(savedProduct.getCategories().contains(secondCategory));

        assertTrue(firstCategory.getProducts().contains(savedProduct));
        assertTrue(secondCategory.getProducts().contains(savedProduct));
        verify(productMapper).toResponse(savedProduct);
    }

    @Test
    void shouldPropagateExceptionWhenProductSaveFails() {
        ProductCreateRequest request = new ProductCreateRequest(
                "iPhone",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        Product product = new Product();
        when(productMapper.toEntity(request)).thenReturn(product);

        when(slugGenerator.generate("iPhone")).thenReturn("iphone");
        when(productRepository.existsBySlug("iphone")).thenReturn(false);

        Category category = new Category();
        category.setId(1L);

        when(categoryRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenThrow(new RuntimeException("Database error"));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> productService.createProduct(request)
        );

        assertEquals("Database error", exception.getMessage());

        verify(productRepository).save(any(Product.class));
        verify(productMapper, never()).toResponse(any(Product.class));
    }

    @Test
    void shouldGetProductBySlug() {
        // Arrange
        String slug = "iphone-17";
        ProductStatus status = ProductStatus.ACTIVE;

        Product product = new Product();
        product.setId(1L);
        product.setName("iPhone 17");
        product.setSlug(slug);

        ProductResponse expectedResponse = new ProductResponse(
                1L,
                "iPhone 17",
                slug,
                "Apple smartphone",
                new BigDecimal("999.99"),
                status,
                Set.of(1L),
                10,
                null,
                null
        );

        when(productRepository.findBySlugAndStatus(slug, status))
                .thenReturn(java.util.Optional.of(product));

        when(productMapper.toResponse(product))
                .thenReturn(expectedResponse);

        // Act
        ProductResponse result = productService.getProductBySlug(slug, status);

        // Assert
        assertEquals(expectedResponse, result);

        verify(productRepository).findBySlugAndStatus(slug, status);
        verify(productMapper).toResponse(product);
    }

    @Test
    void shouldThrowExceptionWhenProductNotFoundBySlug() {
        // Arrange
        String slug = "unknown-product";
        ProductStatus status = ProductStatus.ACTIVE;

        when(productRepository.findBySlugAndStatus(slug, status))
                .thenReturn(java.util.Optional.empty());

        // Act & Assert
        ResourceNotFoundException exception = assertThrows(
                ResourceNotFoundException.class,
                () -> productService.getProductBySlug(slug, status)
        );

        assertEquals("Product not found", exception.getMessage());

        verify(productRepository).findBySlugAndStatus(slug, status);
        verifyNoInteractions(productMapper);
    }

    @Test
    void shouldUpdateProductStatus() {
        // Arrange
        Long productId = 1L;
        ProductStatus newStatus = ProductStatus.ACTIVE;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone 17");
        product.setSlug("iphone-17");
        product.setStatus(ProductStatus.DRAFT);

        ProductResponse expectedResponse = new ProductResponse(
                productId,
                "iPhone 17",
                "iphone-17",
                "Apple smartphone",
                new BigDecimal("999.99"),
                newStatus,
                Set.of(1L),
                10,
                null,
                null
        );

        when(productRepository.findById(productId))
                .thenReturn(java.util.Optional.of(product));

        when(productRepository.save(product))
                .thenReturn(product);

        when(productMapper.toResponse(product))
                .thenReturn(expectedResponse);

        // Act
        ProductResponse result = productService.updateProductStatus(productId, newStatus);

        // Assert
        assertEquals(ProductStatus.ACTIVE, product.getStatus());
        assertEquals(expectedResponse, result);

        verify(productRepository).findById(productId);
        verify(productMapper).toResponse(product);
    }

    @Test
    void shouldThrowExceptionWhenProductNotFoundById() {
        // Arrange
        Long productId = 999L;

        when(productRepository.findById(productId))
                .thenReturn(java.util.Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.updateProductStatus(
                        productId,
                        ProductStatus.ACTIVE
                )
        );

        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any());
        verifyNoInteractions(productMapper);
    }

    @Test
    void shouldDeleteProduct() {
        // Arrange
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone 17");

        when(productRepository.findById(productId))
                .thenReturn(java.util.Optional.of(product));

        // Act
        productService.deleteProduct(productId);

        // Assert
        verify(productRepository).findById(productId);
        verify(productRepository).delete(product);
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistingProduct() {
        // Arrange
        Long productId = 999L;

        when(productRepository.findById(productId))
                .thenReturn(java.util.Optional.empty());

        // Act & Assert
        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.deleteProduct(productId)
        );

        verify(productRepository).findById(productId);
        verify(productRepository, never()).delete(any(Product.class));
    }
}