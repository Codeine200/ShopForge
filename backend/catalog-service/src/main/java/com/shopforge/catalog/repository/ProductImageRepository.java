package com.shopforge.catalog.repository;

import com.shopforge.catalog.entity.ProductImage;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProductImageRepository extends JpaRepository<ProductImage, Long> {

    List<ProductImage> findAllByProductIdOrderByPosition(Long productId);

    boolean existsByProductIdAndPrimaryTrue(Long productId);
}