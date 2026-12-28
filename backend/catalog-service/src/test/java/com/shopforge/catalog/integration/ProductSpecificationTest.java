package com.shopforge.catalog.integration;

import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.enums.ProductStatus;
import com.shopforge.catalog.repository.CategoryRepository;
import com.shopforge.catalog.repository.ProductRepository;
import com.shopforge.catalog.specification.ProductSpecification;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;

import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;
import org.testcontainers.postgresql.PostgreSQLContainer;

import java.math.BigDecimal;
import java.util.List;

import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;

import static org.junit.jupiter.api.Assertions.assertEquals;

@DataJpaTest
@Testcontainers
class ProductSpecificationTest {

    @Container
    static final PostgreSQLContainer postgres =
            new PostgreSQLContainer("postgres:17");

    @DynamicPropertySource
    static void configureProperties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url", postgres::getJdbcUrl);
        registry.add("spring.datasource.username", postgres::getUsername);
        registry.add("spring.datasource.password", postgres::getPassword);
    }

    @Autowired
    private ProductRepository productRepository;

    @Autowired
    private CategoryRepository categoryRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @Test
    void shouldFindProductsByStatus() {
        Product activeProduct = createProduct(
                "Active product", "active-product", ProductStatus.ACTIVE
        );
        Product draftProduct = createProduct(
                "Draft product", "draft-product", ProductStatus.DRAFT
        );

        productRepository.saveAll(List.of(activeProduct, draftProduct));

        List<Product> result = productRepository.findAll(
                ProductSpecification.hasStatus(ProductStatus.ACTIVE)
        );

        assertEquals(1, result.size());
        assertEquals("Active product", result.get(0).getName());
    }

    @Test
    void shouldFindProductsByName() {
        Product firstProduct = createProduct(
                "Samsung Galaxy", "samsung-galaxy", ProductStatus.ACTIVE
        );
        Product secondProduct = createProduct(
                "Apple iPhone", "apple-iphone", ProductStatus.ACTIVE
        );
        Product thirdProduct = createProduct(
                "Xiaomi Redmi", "xiaomi-redmi", ProductStatus.ACTIVE
        );

        productRepository.saveAll(
                List.of(firstProduct, secondProduct, thirdProduct)
        );

        List<Product> result = productRepository.findAll(
                ProductSpecification.nameContains("GALAXY")
        );

        assertEquals(1, result.size());
        assertEquals("Samsung Galaxy", result.get(0).getName());
    }

    @Test
    void shouldFindProductsByMinimumPrice() {
        Product cheapProduct = createProduct(
                "Cheap product", "cheap-product", ProductStatus.ACTIVE
        );
        cheapProduct.setPrice(new BigDecimal("50.00"));

        Product mediumProduct = createProduct(
                "Medium product", "medium-product", ProductStatus.ACTIVE
        );
        mediumProduct.setPrice(new BigDecimal("100.00"));

        Product expensiveProduct = createProduct(
                "Expensive product", "expensive-product", ProductStatus.ACTIVE
        );
        expensiveProduct.setPrice(new BigDecimal("200.00"));

        productRepository.saveAll(
                List.of(cheapProduct, mediumProduct, expensiveProduct)
        );

        List<Product> result = productRepository.findAll(
                ProductSpecification.priceGreaterThanOrEqualTo(
                        new BigDecimal("100.00")
                )
        );

        assertEquals(2, result.size());
    }

    @Test
    void shouldFindProductsByMaximumPrice() {
        Product cheapProduct = createProduct(
                "Cheap product", "cheap-product", ProductStatus.ACTIVE
        );
        cheapProduct.setPrice(new BigDecimal("50.00"));

        Product mediumProduct = createProduct(
                "Medium product", "medium-product", ProductStatus.ACTIVE
        );
        mediumProduct.setPrice(new BigDecimal("100.00"));

        Product expensiveProduct = createProduct(
                "Expensive product", "expensive-product", ProductStatus.ACTIVE
        );
        expensiveProduct.setPrice(new BigDecimal("200.00"));

        productRepository.saveAll(
                List.of(cheapProduct, mediumProduct, expensiveProduct)
        );

        List<Product> result = productRepository.findAll(
                ProductSpecification.priceLessThanOrEqualTo(
                        new BigDecimal("100.00")
                )
        );

        assertEquals(2, result.size());
    }

    @Test
    void shouldFindProductsByCategory() {
        Category category = new Category();
        category.setName("Electronics");
        category.setSlug("electronics");

        category = categoryRepository.save(category);

        Product product = createProduct(
                "Samsung Galaxy", "samsung-galaxy", ProductStatus.ACTIVE
        );

        product.getCategories().add(category);

        productRepository.save(product);

        List<Product> result = productRepository.findAll(
                ProductSpecification.belongsToCategory(category.getId())
        );

        assertEquals(1, result.size());
        assertEquals("Samsung Galaxy", result.get(0).getName());
    }

    @Test
    void shouldCombineSpecificationsWithAnd() {
        Product first = createProduct(
                "Samsung Galaxy", "samsung-galaxy", ProductStatus.ACTIVE
        );
        first.setPrice(new BigDecimal("300.00"));

        Product second = createProduct(
                "Samsung Tablet", "samsung-tablet", ProductStatus.DRAFT
        );
        second.setPrice(new BigDecimal("200.00"));

        Product third = createProduct(
                "Apple iPhone", "apple-iphone", ProductStatus.ACTIVE
        );
        third.setPrice(new BigDecimal("400.00"));

        Product fourth = createProduct(
                "Samsung TV", "samsung-tv", ProductStatus.ACTIVE
        );
        fourth.setPrice(new BigDecimal("600.00"));

        productRepository.saveAll(List.of(first, second, third, fourth));

        var specification = ProductSpecification.hasStatus(ProductStatus.ACTIVE)
                .and(ProductSpecification.nameContains("Samsung"))
                .and(ProductSpecification.priceGreaterThanOrEqualTo(new BigDecimal("100.00")))
                .and(ProductSpecification.priceLessThanOrEqualTo(new BigDecimal("500.00")));

        List<Product> result = productRepository.findAll(specification);

        assertEquals(1, result.size());
        assertEquals("Samsung Galaxy", result.get(0).getName());
    }

    @Test
    void shouldCombineSpecificationsWithAndAndOr() {
        Product samsung = createProduct(
                "Samsung Galaxy", "samsung-galaxy", ProductStatus.ACTIVE
        );
        samsung.setPrice(new BigDecimal("300.00"));

        Product expensiveApple = createProduct(
                "Apple iPhone", "apple-iphone", ProductStatus.ACTIVE
        );
        expensiveApple.setPrice(new BigDecimal("700.00"));

        Product draftSamsung = createProduct(
                "Samsung Tablet", "samsung-tablet", ProductStatus.DRAFT
        );
        draftSamsung.setPrice(new BigDecimal("600.00"));

        Product cheapXiaomi = createProduct(
                "Xiaomi Redmi", "xiaomi-redmi", ProductStatus.ACTIVE
        );
        cheapXiaomi.setPrice(new BigDecimal("200.00"));

        productRepository.saveAll(
                List.of(samsung, expensiveApple, draftSamsung, cheapXiaomi)
        );

        var specification = ProductSpecification.hasStatus(ProductStatus.ACTIVE)
                .and(
                        ProductSpecification.nameContains("Samsung")
                                .or(ProductSpecification.priceGreaterThanOrEqualTo(
                                        new BigDecimal("500.00")
                                ))
                );

        List<Product> result = productRepository.findAll(specification);

        assertEquals(2, result.size());
    }

    @Test
    void shouldReturnAllProductsWhenSpecificationIsEmpty() {
        Product first = createProduct(
                "Samsung Galaxy", "samsung-galaxy", ProductStatus.ACTIVE
        );
        Product second = createProduct(
                "Apple iPhone", "apple-iphone", ProductStatus.DRAFT
        );

        productRepository.saveAll(List.of(first, second));

        var specification = ProductSpecification.hasStatus(null)
                .and(ProductSpecification.nameContains(" "))
                .and(ProductSpecification.priceGreaterThanOrEqualTo(null))
                .and(ProductSpecification.priceLessThanOrEqualTo(null));

        List<Product> result = productRepository.findAll(specification);

        assertEquals(2, result.size());
    }

    @Test
    void shouldApplySpecificationWithPaginationAndSorting() {
        Product first = createProduct(
                "Samsung A", "samsung-a", ProductStatus.ACTIVE
        );
        first.setPrice(new BigDecimal("100.00"));

        Product second = createProduct(
                "Samsung B", "samsung-b", ProductStatus.ACTIVE
        );
        second.setPrice(new BigDecimal("300.00"));

        Product third = createProduct(
                "Samsung C", "samsung-c", ProductStatus.ACTIVE
        );
        third.setPrice(new BigDecimal("200.00"));

        Product fourth = createProduct(
                "Apple iPhone", "apple-iphone", ProductStatus.ACTIVE
        );
        fourth.setPrice(new BigDecimal("150.00"));

        productRepository.saveAll(List.of(first, second, third, fourth));

        var specification = ProductSpecification.hasStatus(ProductStatus.ACTIVE)
                .and(ProductSpecification.nameContains("Samsung"));

        Pageable pageable = PageRequest.of(
                0,
                2,
                Sort.by("price").ascending()
        );

        Page<Product> result = productRepository.findAll(specification, pageable);

        assertEquals(2, result.getContent().size());
        assertEquals(3, result.getTotalElements());
        assertEquals("Samsung A", result.getContent().get(0).getName());
        assertEquals("Samsung C", result.getContent().get(1).getName());
    }

    @Test
    void shouldNotReturnDuplicateProductsForCategory() {
        Category electronics = new Category();
        electronics.setName("Electronics");
        electronics.setSlug("electronics");
        electronics = categoryRepository.save(electronics);

        Product product = createProduct(
                "Samsung Galaxy", "samsung-galaxy", ProductStatus.ACTIVE
        );

        product.getCategories().add(electronics);

        Category smartphones = new Category();
        smartphones.setName("Smartphones");
        smartphones.setSlug("smartphones");
        smartphones = categoryRepository.save(smartphones);

        product.getCategories().add(smartphones);

        productRepository.save(product);

        List<Product> result = productRepository.findAll(
                ProductSpecification.belongsToCategory(electronics.getId())
                        .or(ProductSpecification.belongsToCategory(smartphones.getId()))
        );

        assertEquals(1, result.size());
    }

     private Product createProduct(String name, String slug, ProductStatus status) {
        Product product = new Product();
        product.setName(name);
        product.setSlug(slug);
        product.setPrice(new BigDecimal("100.00"));
        product.setStatus(status);
        return product;
    }
}
