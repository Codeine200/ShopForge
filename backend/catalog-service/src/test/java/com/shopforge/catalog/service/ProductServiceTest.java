
package com.shopforge.catalog.service;

import com.shopforge.catalog.dto.product.ProductCreateRequest;
import com.shopforge.catalog.dto.product.ProductListResponse;
import com.shopforge.catalog.dto.product.ProductResponse;
import com.shopforge.catalog.dto.product.ProductSearchRequest;
import com.shopforge.catalog.dto.product.ProductUpdateRequest;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.entity.ProductInventory;
import com.shopforge.catalog.enums.ProductStatus;
import com.shopforge.catalog.exception.ResourceConflictException;
import com.shopforge.catalog.exception.ResourceNotFoundException;
import com.shopforge.catalog.mapper.ProductMapper;
import com.shopforge.catalog.repository.CategoryRepository;
import com.shopforge.catalog.repository.ProductRepository;
import com.shopforge.catalog.util.SlugGenerator;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.Spy;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.jpa.domain.Specification;

import java.math.BigDecimal;
import java.util.HashSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @Mock
    private CategoryRepository categoryRepository;

    @Spy
    private ProductMapper productMapper = Mappers.getMapper(ProductMapper.class);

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
                Set.of(5L)
        );

        Page<Product> productPage = new PageImpl<>(List.of(product));

        when(productRepository.findAll(
                any(Specification.class),
                eq(pageable)
        )).thenReturn(productPage);

        doReturn(response)
                .when(productMapper).toListResponse(product);

        Page<ProductListResponse> result =
                productService.getProducts(request, pageable);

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

        doReturn(mappedProduct)
                .when(productMapper).toEntity(request);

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

        doReturn(expectedResponse)
                .when(productMapper).toResponse(mappedProduct);

        ProductResponse result = productService.createProduct(request);

        assertEquals("iPhone", result.name());
        assertEquals("iphone", result.slug());

        ArgumentCaptor<Product> captor =
                ArgumentCaptor.forClass(Product.class);

        verify(productRepository).save(captor.capture());

        Product savedProduct = captor.getValue();

        assertTrue(savedProduct.getCategories().contains(category));
        assertTrue(category.getProducts().contains(savedProduct));
        assertEquals("iphone", savedProduct.getSlug());
        assertEquals(ProductStatus.DRAFT, savedProduct.getStatus());

        ProductInventory inventory = savedProduct.getInventory();

        assertNotNull(inventory);
        assertSame(savedProduct, inventory.getProduct());
        assertEquals(10, inventory.getQuantityOnHand());
        assertEquals(0, inventory.getQuantityReserved());
        assertEquals(10, inventory.getAvailable());

        verify(categoryRepository).findAllById(Set.of(1L));
        verify(slugGenerator).generate("iPhone");
        verify(productRepository).existsBySlug("iphone");
        verify(productRepository).save(savedProduct);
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

        doReturn(product).when(productMapper).toEntity(request);

        when(slugGenerator.generate("iPhone")).thenReturn("iphone");

        when(productRepository.existsBySlug("iphone")).thenReturn(true);
        when(productRepository.existsBySlug("iphone-2")).thenReturn(false);

        Category category = new Category();
        category.setId(1L);

        when(categoryRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doReturn(null)
                .when(productMapper).toResponse(any(Product.class));

        productService.createProduct(request);

        ArgumentCaptor<Product> captor =
                ArgumentCaptor.forClass(Product.class);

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

        doReturn(product).when(productMapper).toEntity(request);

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

        doReturn(product).when(productMapper).toEntity(request);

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

        doReturn(null)
                .when(productMapper).toResponse(any(Product.class));

        productService.createProduct(request);

        ArgumentCaptor<Product> captor =
                ArgumentCaptor.forClass(Product.class);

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

        doReturn(product).when(productMapper).toEntity(request);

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
                .thenReturn(Optional.of(product));

        doReturn(expectedResponse)
                .when(productMapper).toResponse(product);

        ProductResponse result = productService.getProductBySlug(slug, status);

        assertEquals(expectedResponse, result);

        verify(productRepository).findBySlugAndStatus(slug, status);
        verify(productMapper).toResponse(product);
    }

    @Test
    void shouldThrowExceptionWhenProductNotFoundBySlug() {
        String slug = "unknown-product";
        ProductStatus status = ProductStatus.ACTIVE;

        when(productRepository.findBySlugAndStatus(slug, status))
                .thenReturn(Optional.empty());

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
                .thenReturn(Optional.of(product));

        when(productRepository.save(product)).thenReturn(product);

        doReturn(expectedResponse)
                .when(productMapper).toResponse(product);

        ProductResponse result =
                productService.updateProductStatus(productId, newStatus);

        assertEquals(ProductStatus.ACTIVE, product.getStatus());
        assertEquals(expectedResponse, result);

        verify(productRepository).findById(productId);
        verify(productMapper).toResponse(product);
    }

    @Test
    void shouldThrowExceptionWhenProductNotFoundById() {
        Long productId = 999L;

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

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
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone 17");

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        productService.deleteProduct(productId);

        verify(productRepository).findById(productId);
        verify(productRepository).delete(product);
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistingProduct() {
        Long productId = 999L;

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.deleteProduct(productId)
        );

        verify(productRepository).findById(productId);
        verify(productRepository, never()).delete(any(Product.class));
    }

    @Test
    void shouldThrowExceptionWhenUpdatingNonExistingProduct() {
        Long productId = 999L;

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone 17",
                "Apple smartphone",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.updateProduct(productId, request)
        );

        verify(productRepository).findById(productId);
        verify(productRepository, never()).save(any(Product.class));
        verifyNoInteractions(productMapper);
        verifyNoInteractions(categoryRepository);
    }

    @Test
    void shouldUpdateProduct() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("Old iPhone");
        product.setSlug("old-iphone");
        product.setStatus(ProductStatus.DRAFT);

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(5);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "New iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(category));

        when(slugGenerator.generate("New iPhone"))
                .thenReturn("new-iphone");

        when(productRepository.existsBySlug("new-iphone"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        ProductResponse result =
                productService.updateProduct(productId, request);

        assertEquals("New iPhone", result.name());
        assertEquals("new-iphone", result.slug());
        assertEquals("Updated description", result.description());
        assertEquals(new BigDecimal("999.99"), result.price());

        assertEquals("New iPhone", product.getName());
        assertEquals("new-iphone", product.getSlug());
        assertEquals(10, product.getInventory().getQuantityOnHand());

        assertEquals(2, product.getInventory().getQuantityReserved());
        assertEquals(1, product.getCategories().size());
        assertTrue(product.getCategories().contains(category));
        assertTrue(category.getProducts().contains(product));

        verify(productRepository).findById(productId);
        verify(categoryRepository).findAllById(request.categoryIds());
        verify(slugGenerator).generate("New iPhone");
        verify(productRepository).existsBySlug("new-iphone");
        verify(productRepository).save(product);
        verify(productMapper).updateEntity(request, product);
        verify(productMapper).toResponse(product);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingQuantityBelowReservedQuantity() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(5);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                4
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(Set.of(1L)))
                .thenReturn(List.of(category));

        ResourceConflictException exception = assertThrows(
                ResourceConflictException.class,
                () -> productService.updateProduct(productId, request)
        );

        assertEquals(
                "Quantity cannot be less than reserved quantity",
                exception.getMessage()
        );

        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldUpdateProductCategories() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category oldCategory = new Category();
        oldCategory.setId(1L);
        oldCategory.setProducts(new HashSet<>());

        Category retainedCategory = new Category();
        retainedCategory.setId(2L);
        retainedCategory.setProducts(new HashSet<>());

        // Different Java object, but the same database ID
        Category sameCategoryDifferentInstance = new Category();
        sameCategoryDifferentInstance.setId(2L);
        sameCategoryDifferentInstance.setProducts(new HashSet<>());

        Category newCategory = new Category();
        newCategory.setId(3L);
        newCategory.setProducts(new HashSet<>());

        Set<Category> currentCategories = new HashSet<>(
                Set.of(oldCategory, retainedCategory)
        );

        product.setCategories(currentCategories);

        oldCategory.getProducts().add(product);
        retainedCategory.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(2L, 3L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(sameCategoryDifferentInstance, newCategory));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doReturn(null).when(productMapper).toResponse(product);

        productService.updateProduct(productId, request);

        // The original category instance must be preserved
        assertSame(
                retainedCategory,
                product.getCategories().stream()
                        .filter(category -> category.getId().equals(2L))
                        .findFirst()
                        .orElseThrow()
        );

        // The duplicate instance must not be associated with the product
        assertFalse(sameCategoryDifferentInstance.getProducts().contains(product));
    }

    @Test
    void shouldGenerateNewSlugWhenProductNameChanges() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "New iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(category));

        when(slugGenerator.generate("New iPhone"))
                .thenReturn("new-iphone");

        when(productRepository.existsBySlug("new-iphone"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doReturn(null).when(productMapper).toResponse(product);

        productService.updateProduct(productId, request);

        assertEquals("New iPhone", product.getName());
        assertEquals("new-iphone", product.getSlug());

        verify(slugGenerator).generate("New iPhone");
    }

    @Test
    void shouldNotRegenerateSlugWhenProductNameRemainsUnchanged() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doReturn(null).when(productMapper).toResponse(product);

        productService.updateProduct(productId, request);

        assertEquals("iphone", product.getSlug());

        verifyNoInteractions(slugGenerator);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingProductWithNonExistingCategory() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category existingCategory = new Category();
        existingCategory.setId(1L);
        existingCategory.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(existingCategory)));
        existingCategory.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L, 2L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(existingCategory));

        assertThrows(
                ResourceNotFoundException.class,
                () -> productService.updateProduct(productId, request)
        );

        verify(categoryRepository).findAllById(request.categoryIds());
        verify(productRepository, never()).save(any(Product.class));
    }

    @Test
    void shouldPropagateExceptionWhenProductUpdateFails() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenThrow(new RuntimeException("Database error"));

        RuntimeException exception = assertThrows(
                RuntimeException.class,
                () -> productService.updateProduct(productId, request)
        );

        assertEquals("Database error", exception.getMessage());

        verify(productRepository).save(product);
        verify(productMapper, never()).toResponse(any(Product.class));
    }

    @Test
    void shouldAllowUpdatingQuantityToReservedQuantity() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(5);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                5
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(category));

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doReturn(null).when(productMapper).toResponse(product);

        productService.updateProduct(productId, request);

        assertEquals(5, inventory.getQuantityOnHand());
        assertEquals(5, inventory.getQuantityReserved());
        assertEquals(0, inventory.getAvailable());

        verify(productRepository).save(product);
    }

    @Test
    void shouldGenerateUniqueSlugWhenUpdatingProductAndBaseSlugAlreadyExists() {
        Long productId = 1L;

        Product product = new Product();
        product.setId(productId);
        product.setName("iPhone");
        product.setSlug("iphone");

        ProductInventory inventory = new ProductInventory();
        inventory.setQuantityOnHand(10);
        inventory.setQuantityReserved(2);
        inventory.setProduct(product);
        product.setInventory(inventory);

        Category category = new Category();
        category.setId(1L);
        category.setProducts(new HashSet<>());

        product.setCategories(new HashSet<>(Set.of(category)));
        category.getProducts().add(product);

        ProductUpdateRequest request = new ProductUpdateRequest(
                "New iPhone",
                "Updated description",
                new BigDecimal("999.99"),
                Set.of(1L),
                10
        );

        when(productRepository.findById(productId))
                .thenReturn(Optional.of(product));

        when(categoryRepository.findAllById(request.categoryIds()))
                .thenReturn(List.of(category));

        when(slugGenerator.generate("New iPhone"))
                .thenReturn("new-iphone");

        when(productRepository.existsBySlug("new-iphone"))
                .thenReturn(true);

        when(productRepository.existsBySlug("new-iphone-2"))
                .thenReturn(false);

        when(productRepository.save(any(Product.class)))
                .thenAnswer(invocation -> invocation.getArgument(0));

        doReturn(null).when(productMapper).toResponse(product);

        productService.updateProduct(productId, request);

        assertEquals("New iPhone", product.getName());
        assertEquals("new-iphone-2", product.getSlug());

        verify(slugGenerator).generate("New iPhone");
        verify(productRepository).existsBySlug("new-iphone");
        verify(productRepository).existsBySlug("new-iphone-2");
        verify(productRepository).save(product);
    }
}
