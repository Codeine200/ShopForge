package com.shopforge.catalog.repository;

import com.shopforge.catalog.entity.ProductInventory;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductInventoryRepository
        extends JpaRepository<ProductInventory, Long> {
}