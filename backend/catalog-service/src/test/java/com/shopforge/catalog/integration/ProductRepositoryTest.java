package com.shopforge.catalog.integration;

import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.enums.ProductStatus;
import com.shopforge.catalog.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.math.BigDecimal;
import java.util.Optional;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import java.util.List;

@DataJpaTest
@Testcontainers
class ProductRepositoryTest {

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @Autowired
    private ProductRepository productRepository;

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Test
    void shouldSaveProduct() {
        Product product = new Product();
        product.setName("Test Product");
        product.setSlug("test-product");
        product.setPrice(new BigDecimal("99.99"));
        product.setStatus(ProductStatus.DRAFT);

        Product savedProduct = productRepository.save(product);

        assertNotNull(savedProduct.getId());
        assertEquals("Test Product", savedProduct.getName());
    }

    @Test
    void shouldFindProductById() {
        Product product = new Product();
        product.setName("Test Product");
        product.setSlug("test-product");
        product.setPrice(new BigDecimal("99.99"));
        product.setStatus(ProductStatus.DRAFT);

        Product savedProduct = productRepository.save(product);

        Optional<Product> foundProduct =
                productRepository.findById(savedProduct.getId());

        assertTrue(foundProduct.isPresent());
        assertEquals("Test Product", foundProduct.get().getName());
        assertEquals("test-product", foundProduct.get().getSlug());
    }

    @Test
    void shouldFindProductBySlug() {
        Product product = new Product();
        product.setName("Test Product");
        product.setSlug("test-product");
        product.setPrice(new BigDecimal("99.99"));
        product.setStatus(ProductStatus.DRAFT);

        productRepository.save(product);

        Optional<Product> foundProduct =
                productRepository.findBySlug("test-product");

        assertTrue(foundProduct.isPresent());
        assertEquals("Test Product", foundProduct.get().getName());
    }

    @Test
    void shouldReturnProductsWithPaginationAndSorting() {
        Product first = createProduct("Product A", "product-a", "100.00");
        Product second = createProduct("Product B", "product-b", "300.00");
        Product third = createProduct("Product C", "product-c", "200.00");

        productRepository.saveAll(List.of(first, second, third));

        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by("price").ascending()
        );

        Page<Product> result = productRepository.findAll(pageable);

        assertEquals(2, result.getContent().size());
        assertEquals(3, result.getTotalElements());
        assertEquals("Product A", result.getContent().get(0).getName());
        assertEquals("Product C", result.getContent().get(1).getName());
    }

    private Product createProduct(String name, String slug, String price) {
        Product product = new Product();
        product.setName(name);
        product.setSlug(slug);
        product.setPrice(new BigDecimal(price));
        product.setStatus(ProductStatus.DRAFT);
        return product;
    }
}