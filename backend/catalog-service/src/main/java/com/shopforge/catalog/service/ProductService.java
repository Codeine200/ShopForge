package com.shopforge.catalog.service;

import com.shopforge.catalog.dto.product.ProductUpdateRequest;
import com.shopforge.catalog.exception.ResourceConflictException;
import com.shopforge.catalog.repository.ProductImageRepository;
import com.shopforge.catalog.storage.ImageStorage;
import com.shopforge.catalog.util.SlugGenerator;
import com.shopforge.catalog.dto.product.ProductCreateRequest;
import com.shopforge.catalog.dto.product.ProductResponse;
import com.shopforge.catalog.dto.product.ProductSearchRequest;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.entity.ProductInventory;
import com.shopforge.catalog.enums.ProductStatus;
import com.shopforge.catalog.exception.ResourceNotFoundException;
import com.shopforge.catalog.mapper.ProductMapper;
import com.shopforge.catalog.repository.CategoryRepository;
import com.shopforge.catalog.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import java.math.BigDecimal;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import com.shopforge.catalog.specification.ProductSpecification;
import com.shopforge.catalog.dto.product.ProductListResponse;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.support.TransactionTemplate;
import org.springframework.web.multipart.MultipartFile;
import com.shopforge.catalog.entity.ProductImage;
import com.shopforge.catalog.storage.StoredImageVariants;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Objects;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final CategoryRepository categoryRepository;
    private final ProductMapper productMapper;
    private final SlugGenerator slugGenerator;
    private final ProductImageService productImageService;
    private final TransactionTemplate transactionTemplate;
    private final ImageStorage imageStorage;

    private Product getProduct(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found")
                );
    }

    @Transactional
    public ProductResponse createProduct(ProductCreateRequest request) {
        Product product = createProductEntity(request);
        List<Category> categories = getCategories(request.categoryIds());
        assignCategories(product, categories);
        createInventory(product, request.quantity());
        Product savedProduct = productRepository.save(product);
        return productMapper.toResponse(savedProduct);
    }

    private void assignCategories(Product product, List<Category> categories) {
        for (Category category : categories) {
            product.getCategories().add(category);
            category.getProducts().add(product);
        }
    }

    private Product createProductEntity(ProductCreateRequest request) {
        Product product = productMapper.toEntity(request);
        product.setSlug(generateUniqueSlug(request.name()));
        return product;
    }

    private void createInventory(Product product, Integer quantity) {
        ProductInventory inventory = new ProductInventory();

        inventory.setProduct(product);
        inventory.setQuantityOnHand(quantity);
        inventory.setQuantityReserved(0);

        product.setInventory(inventory);
    }

    private String generateUniqueSlug(String name) {
        String baseSlug = slugGenerator.generate(name);

        String slug = baseSlug;
        int counter = 2;

        while (productRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + counter;
            counter++;
        }

        return slug;
    }

    private List<Category> getCategories(Set<Long> categoryIds) {
        List<Category> categories = categoryRepository.findAllById(categoryIds);

        if (categories.size() != categoryIds.size()) {
            throw new ResourceNotFoundException("One or more categories not found");
        }

        return categories;
    }

    @Transactional(readOnly = true)
    public Page<ProductListResponse> getProducts(
            ProductSearchRequest request,
            Pageable pageable
    ) {
        BigDecimal minPrice = request.minPrice();
        BigDecimal maxPrice = request.maxPrice();

        Specification<Product> specification =
                Specification
                        .where(ProductSpecification.hasStatus(request.status()))
                        .and(ProductSpecification.belongsToCategory(request.categoryId()))
                        .and(ProductSpecification.nameContains(request.name()))
                        .and(ProductSpecification.priceGreaterThanOrEqualTo(minPrice))
                        .and(ProductSpecification.priceLessThanOrEqualTo(maxPrice));

        return productRepository.findAll(specification, pageable)
                .map(productMapper::toListResponse);
    }

    @Transactional(readOnly = true)
    public ProductResponse getProductBySlug(String slug, ProductStatus status) {
        Product product = productRepository
                .findBySlugAndStatus(slug, status)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found")
                );

        return productMapper.toResponse(product);
    }

    @Transactional
    public ProductResponse updateProductStatus(Long id, ProductStatus status) {
        Product product = productRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Product not found")
                );

        product.setStatus(status);
        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    @Transactional
    public void deleteProduct(Long id) {
        List<String> storageKeys = Objects.requireNonNull(
            transactionTemplate.execute(status -> {
                Product product = productRepository.findById(id)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Product not found")
                        );

                List<String> keys = product.getImages().stream()
                        .flatMap(image -> java.util.stream.Stream.of(
                                image.getMediumKey(),
                                image.getThumbnailKey()
                        ))
                        .toList();

                productRepository.delete(product);

                return keys;
            })
        );

        for (String storageKey : storageKeys) {
            imageStorage.delete(storageKey);
        }
    }

    @Transactional
    public ProductResponse updateProduct(Long id, ProductUpdateRequest request) {
        Product product = getProduct(id);

        updateSlug(product, request.name());
        productMapper.updateEntity(request, product);
        updateCategories(product, request.categoryIds());
        updateInventory(product, request.quantity());

        Product savedProduct = productRepository.save(product);

        return productMapper.toResponse(savedProduct);
    }

    public void uploadImages(Long productId, List<MultipartFile> files) {
        if (files == null || files.isEmpty()) {
            throw new IllegalArgumentException("At least one image is required");
        }

        if (!productRepository.existsById(productId)) {
            throw new ResourceNotFoundException("Product not found");
        }

        List<StoredImageVariants> uploadedImages = new ArrayList<>();

        try {
            for (MultipartFile file : files) {
                uploadedImages.add(productImageService.upload(productId, file));
            }

            transactionTemplate.executeWithoutResult(status -> {
                Product product = productRepository.findByIdForUpdate(productId)
                        .orElseThrow(() ->
                                new ResourceNotFoundException("Product not found")
                        );

                int currentImageCount = product.getImages().size();

                for (StoredImageVariants variants : uploadedImages) {
                    ProductImage image = new ProductImage();
                    image.setMediumKey(variants.mediumKey());
                    image.setThumbnailKey(variants.thumbnailKey());

                    product.addImage(image);
                }

                productRepository.save(product);
            });

        } catch (RuntimeException e) {
            for (StoredImageVariants variants : uploadedImages) {
                deleteUploadedImage(variants.mediumKey(), e);
                deleteUploadedImage(variants.thumbnailKey(), e);
            }

            throw e;
        }
    }

    public void deleteImage(Long productId, Long imageId) {
        List<String> storageKeys = Objects.requireNonNull(
                transactionTemplate.execute(status -> {
                    Product product = productRepository.findByIdForUpdate(productId)
                            .orElseThrow(() ->
                                    new ResourceNotFoundException("Product not found")
                            );

                    ProductImage image = product.getImages().stream()
                            .filter(item -> item.getId().equals(imageId))
                            .findFirst()
                            .orElseThrow(() ->
                                    new ResourceNotFoundException("Product image not found")
                            );

                    List<String> keys = List.of(
                            image.getMediumKey(),
                            image.getThumbnailKey()
                    );

                    product.removeImage(image);

                    return keys;
                }),
                "Transaction returned null"
        );

        for (String storageKey : storageKeys) {
            imageStorage.delete(storageKey);
        }
    }

    public void setPrimaryImage(Long productId, Long imageId) {
        transactionTemplate.executeWithoutResult(status -> {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Product not found")
                    );

            ProductImage image = product.getImages().stream()
                    .filter(item -> item.getId().equals(imageId))
                    .findFirst()
                    .orElseThrow(() ->
                            new ResourceNotFoundException("Product image not found")
                    );

            product.setPrimaryImage(image);
        });
    }

    private void deleteUploadedImage(String storageKey, RuntimeException exception) {
        try {
            imageStorage.delete(storageKey);
        } catch (RuntimeException cleanupException) {
            exception.addSuppressed(cleanupException);
        }
    }

    private void updateCategories(Product product, Set<Long> categoryIds) {
        List<Category> categories = getCategories(categoryIds);
        Set<Category> newCategories = new HashSet<>(categories);

        Set<Category> currentCategories = product.getCategories();

        currentCategories.removeIf(category -> {
            if (newCategories.contains(category)) {
                return false;
            }

            category.getProducts().remove(product);
            return true;
        });

        for (Category category : newCategories) {
            if (currentCategories.add(category)) {
                category.getProducts().add(product);
            }
        }
    }

    private void updateSlug(Product product, String newName) {
        if (!product.getName().equals(newName)) {
            product.setSlug(generateUniqueSlug(newName));
        }
    }

    private void updateInventory(Product product, Integer newQuantity) {
        ProductInventory inventory = product.getInventory();

        if (newQuantity < inventory.getQuantityReserved()) {
            throw new ResourceConflictException(
                    "Quantity cannot be less than reserved quantity"
            );
        }

        inventory.setQuantityOnHand(newQuantity);
    }

}