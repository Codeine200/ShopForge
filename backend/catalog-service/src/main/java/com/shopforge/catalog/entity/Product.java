package com.shopforge.catalog.entity;

import com.shopforge.catalog.enums.ProductStatus;
import jakarta.persistence.*;
import lombok.Getter;
import lombok.Setter;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

@Getter
@Setter
@Entity
@Table(name = "products")
public class Product {

    @Id
    @GeneratedValue(strategy = GenerationType.SEQUENCE, generator = "products_seq")
    @SequenceGenerator(
            name = "products_seq",
            sequenceName = "products_id_seq",
            allocationSize = 1
    )
    private Long id;

    @Column(nullable = false)
    private String name;

    @Column(nullable = false, unique = true)
    private String slug;

    @Column(columnDefinition = "TEXT")
    private String description;

    @Column(nullable = false, precision = 12, scale = 2)
    private BigDecimal price;

    @Enumerated(EnumType.STRING)
    @Column(nullable = false, length = 30)
    private ProductStatus status = ProductStatus.DRAFT;

    @Column(name = "created_at", nullable = false, updatable = false)
    private Instant createdAt;

    @Column(name = "updated_at", nullable = false)
    private Instant updatedAt;

    @OneToMany(
            mappedBy = "product",
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private List<ProductImage> images = new ArrayList<>();

    @OneToOne(
            mappedBy = "product",
            fetch = FetchType.LAZY,
            cascade = CascadeType.ALL,
            orphanRemoval = true
    )
    private ProductInventory inventory;

    @ManyToMany
    @JoinTable(
            name = "product_categories",
            joinColumns = @JoinColumn(name = "product_id"),
            inverseJoinColumns = @JoinColumn(name = "category_id")
    )
    private Set<Category> categories = new HashSet<>();

    @PrePersist
    protected void onCreate() {
        Instant now = Instant.now();
        createdAt = now;
        updatedAt = now;
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = Instant.now();
    }

    public void addImage(ProductImage image) {
        image.setProduct(this);
        image.setPosition(
                images.stream()
                        .mapToInt(ProductImage::getPosition)
                        .max()
                        .orElse(-1) + 1
        );
        image.setPrimary(images.isEmpty());

        images.add(image);
    }

    public void removeImage(ProductImage image) {
        images.remove(image);

        if (image.isPrimary() && !images.isEmpty()) {
            images.stream()
                    .min(Comparator.comparingInt(ProductImage::getPosition))
                    .ifPresent(nextPrimary -> nextPrimary.setPrimary(true));
        }
    }

    public void setPrimaryImage(ProductImage image) {
        if (images.stream().noneMatch(item -> item.getId().equals(image.getId()))) {
            throw new IllegalArgumentException(
                    "Image does not belong to this product"
            );
        }

        for (ProductImage productImage : images) {
            productImage.setPrimary(productImage.equals(image));
        }
    }
}