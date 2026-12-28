package com.shopforge.catalog.repository;

import com.shopforge.catalog.entity.Category;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;

import java.util.List;
import java.util.Optional;

public interface CategoryRepository extends JpaRepository<Category, Long> {

    Optional<Category> findBySlug(String slug);

    boolean existsBySlug(String slug);

    boolean existsByNameIgnoreCase(String name);

    @Query("""
        SELECT c
        FROM Category c
        LEFT JOIN FETCH c.parent
        """)
    List<Category> findAllWithParent();
}