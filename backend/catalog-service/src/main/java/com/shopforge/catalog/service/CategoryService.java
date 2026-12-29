package com.shopforge.catalog.service;

import com.shopforge.catalog.dto.category.CategoryUpdateRequest;
import com.shopforge.catalog.util.SlugGenerator;
import com.shopforge.catalog.dto.category.CategoryCreateRequest;
import com.shopforge.catalog.dto.category.CategoryResponse;
import com.shopforge.catalog.dto.category.CategoryTreeResponse;
import com.shopforge.catalog.entity.Category;
import com.shopforge.catalog.exception.ResourceConflictException;
import com.shopforge.catalog.exception.ResourceNotFoundException;
import com.shopforge.catalog.mapper.CategoryMapper;
import com.shopforge.catalog.repository.CategoryRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

@Service
@RequiredArgsConstructor
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;
    private final SlugGenerator slugGenerator;

    @Transactional
    public CategoryResponse createCategory(CategoryCreateRequest request) {

        Category category = categoryMapper.toEntity(request);

        category.setSlug(generateUniqueSlug(request.name()));

        if (request.parentId() != null) {
            Category parent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() ->
                            new ResourceConflictException("Parent category not found")
                    );

            parent.addChild(category);
        }

        Category savedCategory = categoryRepository.save(category);

        return categoryMapper.toResponse(savedCategory);
    }

    private String generateUniqueSlug(String name) {

        String baseSlug = slugGenerator.generate(name);
        String slug = baseSlug;
        int counter = 2;

        while (categoryRepository.existsBySlug(slug)) {
            slug = baseSlug + "-" + counter;
            counter++;
        }

        return slug;
    }

    @Transactional(readOnly = true)
    public CategoryResponse getCategoryById(Long id) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found: " + id)
                );

        return categoryMapper.toResponse(category);
    }

    @Transactional(readOnly = true)
    public List<CategoryResponse> getAllCategories() {

        return categoryRepository.findAll()
                .stream()
                .map(categoryMapper::toResponse)
                .toList();
    }

    @Transactional
    public void deleteCategory(Long id) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found: " + id)
                );

        if (!category.getChildren().isEmpty()) {
            throw new ResourceConflictException(
                    "Cannot delete category with child categories"
            );
        }

        if (!category.getProducts().isEmpty()) {
            throw new ResourceConflictException(
                    "Cannot delete category assigned to products"
            );
        }

        categoryRepository.delete(category);
    }

    @Transactional(readOnly = true)
    public List<CategoryTreeResponse> getCategoryTree() {

        List<Category> categories = categoryRepository.findAllWithParent();

        Map<Long, CategoryTreeResponse> categoryMap = new HashMap<>();

        for (Category category : categories) {
            categoryMap.put(
                    category.getId(),
                    new CategoryTreeResponse(
                            category.getId(),
                            category.getName(),
                            category.getSlug(),
                            new ArrayList<>()
                    )
            );
        }

        List<CategoryTreeResponse> roots = new ArrayList<>();

        for (Category category : categories) {

            CategoryTreeResponse current = categoryMap.get(category.getId());

            if (category.getParent() == null) {
                roots.add(current);
            } else {
                CategoryTreeResponse parent =
                        categoryMap.get(category.getParent().getId());

                parent.children().add(current);
            }
        }

        return roots;
    }

    @Transactional
    public CategoryResponse updateCategory(Long id, CategoryUpdateRequest request) {

        Category category = categoryRepository.findById(id)
                .orElseThrow(() ->
                        new ResourceNotFoundException("Category not found: " + id)
                );

        if (!category.getName().equals(request.name())) {
            category.setSlug(generateUniqueSlug(request.name()));
        }

        categoryMapper.updateEntity(request, category);

        if (request.parentId() == null) {
            if (category.getParent() != null) {
                category.getParent().removeChild(category);
            }
        } else if (category.getParent() == null
                || !category.getParent().getId().equals(request.parentId())) {

            Category newParent = categoryRepository.findById(request.parentId())
                    .orElseThrow(() ->
                            new ResourceNotFoundException(
                                    "Parent category not found: " + request.parentId()
                            )
                    );

            Category ancestor = newParent;
            while (ancestor != null) {
                if (ancestor.getId().equals(category.getId())) {
                    throw new ResourceConflictException(
                            "Cannot create a circular category hierarchy"
                    );
                }

                ancestor = ancestor.getParent();
            }

            if (category.getParent() != null) {
                category.getParent().removeChild(category);
            }

            newParent.addChild(category);
        }

        return categoryMapper.toResponse(category);
    }

}