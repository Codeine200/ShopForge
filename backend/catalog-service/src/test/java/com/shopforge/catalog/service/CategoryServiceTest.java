package com.shopforge.catalog.service;

import com.shopforge.catalog.dto.category.CategoryTreeResponse;
import com.shopforge.catalog.dto.category.CategoryUpdateRequest;
import com.shopforge.catalog.entity.Product;
import com.shopforge.catalog.exception.ResourceConflictException;
import com.shopforge.catalog.exception.ResourceNotFoundException;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.junit.jupiter.MockitoExtension;

import com.shopforge.catalog.mapper.CategoryMapper;
import com.shopforge.catalog.repository.CategoryRepository;
import com.shopforge.catalog.util.SlugGenerator;
import org.mockito.InjectMocks;
import org.mockito.Mock;

import com.shopforge.catalog.dto.category.CategoryCreateRequest;
import com.shopforge.catalog.dto.category.CategoryResponse;
import com.shopforge.catalog.entity.Category;
import org.junit.jupiter.api.Test;

import java.time.Instant;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class CategoryServiceTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @Mock
    private SlugGenerator slugGenerator;

    @InjectMocks
    private CategoryService categoryService;

    @Test
    void shouldCreateRootCategory() {

        CategoryCreateRequest request = new CategoryCreateRequest(
                "Electronics",
                "Electronic devices",
                null
        );
        Category category = new Category();
        CategoryResponse response = new CategoryResponse(
                1L,
                "Electronics",
                "electronics",
                "Electronic devices",
                null,
                Instant.now(),
                Instant.now()
        );


        when(categoryMapper.toEntity(request)).thenReturn(category);
        when(slugGenerator.generate("Electronics")).thenReturn("electronics");
        when(categoryRepository.existsBySlug("electronics")).thenReturn(false);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        CategoryResponse result = categoryService.createCategory(request);

        assertSame(response, result);
        assertSame("electronics", category.getSlug());

        verify(categoryRepository).save(category);
    }

    @Test
    void shouldCreateChildCategory() {

        CategoryCreateRequest request = new CategoryCreateRequest(
                "Smartphones",
                "Mobile phones",
                10L
        );

        Category parent = new Category();
        Category category = new Category();

        CategoryResponse response = new CategoryResponse(
                11L,
                "Smartphones",
                "smartphones",
                "Mobile phones",
                10L,
                Instant.now(),
                Instant.now()
        );

        when(categoryMapper.toEntity(request)).thenReturn(category);
        when(slugGenerator.generate("Smartphones")).thenReturn("smartphones");
        when(categoryRepository.existsBySlug("smartphones")).thenReturn(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.of(parent));
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        CategoryResponse result = categoryService.createCategory(request);

        assertSame(response, result);
        assertSame(parent, category.getParent());

        verify(categoryRepository).findById(10L);
        verify(categoryRepository).save(category);
    }
    @Test
    void shouldGenerateUniqueSlugWhenSlugAlreadyExists() {

        CategoryCreateRequest request = new CategoryCreateRequest(
                "Electronics",
                "Electronic devices",
                null
        );

        Category category = new Category();

        CategoryResponse response = new CategoryResponse(
                1L,
                "Electronics",
                "electronics-2",
                "Electronic devices",
                null,
                Instant.now(),
                Instant.now()
        );

        when(categoryMapper.toEntity(request)).thenReturn(category);
        when(slugGenerator.generate("Electronics")).thenReturn("electronics");
        when(categoryRepository.existsBySlug("electronics")).thenReturn(true);
        when(categoryRepository.existsBySlug("electronics-2")).thenReturn(false);
        when(categoryRepository.save(category)).thenReturn(category);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        CategoryResponse result = categoryService.createCategory(request);

        assertSame(response, result);
        assertEquals("electronics-2", category.getSlug());

        verify(categoryRepository).existsBySlug("electronics");
        verify(categoryRepository).existsBySlug("electronics-2");
        verify(categoryRepository).save(category);
    }

    @Test
    void shouldThrowExceptionWhenParentCategoryNotFound() {

        CategoryCreateRequest request = new CategoryCreateRequest(
                "Smartphones",
                "Mobile phones",
                10L
        );

        Category category = new Category();

        when(categoryMapper.toEntity(request)).thenReturn(category);
        when(slugGenerator.generate("Smartphones")).thenReturn("smartphones");
        when(categoryRepository.existsBySlug("smartphones")).thenReturn(false);
        when(categoryRepository.findById(10L)).thenReturn(Optional.empty());

        assertThrows(
                ResourceConflictException.class,
                () -> categoryService.createCategory(request)
        );

        verify(categoryRepository).findById(10L);
        verify(categoryRepository, never()).save(any());
    }

    @Test
    void shouldGetCategoryById() {

        Long id = 1L;
        Category category = new Category();

        CategoryResponse response = new CategoryResponse(
                id,
                "Electronics",
                "electronics",
                "Electronic devices",
                null,
                Instant.now(),
                Instant.now()
        );

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));
        when(categoryMapper.toResponse(category)).thenReturn(response);

        CategoryResponse result = categoryService.getCategoryById(id);

        assertSame(response, result);

        verify(categoryRepository).findById(id);
        verify(categoryMapper).toResponse(category);
    }

    @Test
    void shouldThrowExceptionWhenCategoryNotFound() {

        Long id = 100L;

        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.getCategoryById(id)
        );

        verify(categoryRepository).findById(id);
        verify(categoryMapper, never()).toResponse(any());
    }

    @Test
    void shouldGetAllCategories() {

        Category category1 = new Category();
        Category category2 = new Category();

        CategoryResponse response1 = new CategoryResponse(
                1L, "Electronics", "electronics",
                "Electronic devices", null, Instant.now(), Instant.now()
        );

        CategoryResponse response2 = new CategoryResponse(
                2L, "Clothing", "clothing",
                "Clothes", null, Instant.now(), Instant.now()
        );

        when(categoryRepository.findAll()).thenReturn(List.of(category1, category2));
        when(categoryMapper.toResponse(category1)).thenReturn(response1);
        when(categoryMapper.toResponse(category2)).thenReturn(response2);

        List<CategoryResponse> result = categoryService.getAllCategories();

        assertEquals(2, result.size());
        assertEquals(List.of(response1, response2), result);

        verify(categoryRepository).findAll();
        verify(categoryMapper).toResponse(category1);
        verify(categoryMapper).toResponse(category2);
    }

    @Test
    void shouldReturnEmptyListWhenNoCategoriesFound() {

        when(categoryRepository.findAll()).thenReturn(List.of());

        List<CategoryResponse> result = categoryService.getAllCategories();

        assertTrue(result.isEmpty());

        verify(categoryRepository).findAll();
        verify(categoryMapper, never()).toResponse(any());
    }

    @Test
    void shouldDeleteCategory() {

        Long id = 1L;
        Category category = new Category();

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));

        categoryService.deleteCategory(id);

        verify(categoryRepository).findById(id);
        verify(categoryRepository).delete(category);
    }

    @Test
    void shouldThrowExceptionWhenCategoryHasChildren() {

        Long id = 1L;
        Category category = new Category();
        Category child = new Category();

        category.addChild(child);

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));

        assertThrows(
                ResourceConflictException.class,
                () -> categoryService.deleteCategory(id)
        );

        verify(categoryRepository).findById(id);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void shouldThrowExceptionWhenCategoryHasProducts() {

        Long id = 1L;
        Category category = new Category();

        Product product = new Product();
        category.getProducts().add(product);

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));

        assertThrows(
                ResourceConflictException.class,
                () -> categoryService.deleteCategory(id)
        );

        verify(categoryRepository).findById(id);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void shouldThrowExceptionWhenDeletingNonExistingCategory() {

        Long id = 100L;

        when(categoryRepository.findById(id)).thenReturn(Optional.empty());

        assertThrows(
                ResourceNotFoundException.class,
                () -> categoryService.deleteCategory(id)
        );

        verify(categoryRepository).findById(id);
        verify(categoryRepository, never()).delete(any());
    }

    @Test
    void shouldReturnEmptyCategoryTree() {

        when(categoryRepository.findAllWithParent()).thenReturn(List.of());

        List<CategoryTreeResponse> result = categoryService.getCategoryTree();

        assertTrue(result.isEmpty());

        verify(categoryRepository).findAllWithParent();
    }

    @Test
    void shouldReturnRootCategoriesInTree() {

        Category electronics = new Category();
        electronics.setId(1L);
        electronics.setName("Electronics");
        electronics.setSlug("electronics");

        Category clothing = new Category();
        clothing.setId(2L);
        clothing.setName("Clothing");
        clothing.setSlug("clothing");

        when(categoryRepository.findAllWithParent())
                .thenReturn(List.of(electronics, clothing));

        List<CategoryTreeResponse> result = categoryService.getCategoryTree();

        assertEquals(2, result.size());

        assertEquals(1L, result.get(0).id());
        assertEquals("Electronics", result.get(0).name());
        assertTrue(result.get(0).children().isEmpty());

        assertEquals(2L, result.get(1).id());
        assertEquals("Clothing", result.get(1).name());
        assertTrue(result.get(1).children().isEmpty());

        verify(categoryRepository).findAllWithParent();
    }

    @Test
    void shouldReturnNestedCategoryTree() {

        Category electronics = new Category();
        electronics.setId(1L);
        electronics.setName("Electronics");
        electronics.setSlug("electronics");

        Category computers = new Category();
        computers.setId(2L);
        computers.setName("Computers");
        computers.setSlug("computers");

        Category laptops = new Category();
        laptops.setId(3L);
        laptops.setName("Laptops");
        laptops.setSlug("laptops");

        electronics.addChild(computers);
        computers.addChild(laptops);

        when(categoryRepository.findAllWithParent())
                .thenReturn(List.of(electronics, computers, laptops));

        List<CategoryTreeResponse> result = categoryService.getCategoryTree();

        assertEquals(1, result.size());

        CategoryTreeResponse electronicsNode = result.get(0);
        assertEquals("Electronics", electronicsNode.name());
        assertEquals(1, electronicsNode.children().size());

        CategoryTreeResponse computersNode = electronicsNode.children().get(0);
        assertEquals("Computers", computersNode.name());
        assertEquals(1, computersNode.children().size());

        CategoryTreeResponse laptopsNode = computersNode.children().get(0);
        assertEquals("Laptops", laptopsNode.name());
        assertTrue(laptopsNode.children().isEmpty());

        verify(categoryRepository).findAllWithParent();
    }

    @Test
    void shouldUpdateCategoryNameAndDescription() {

        Long id = 1L;

        CategoryUpdateRequest request = new CategoryUpdateRequest(
                "Smartphones",
                "Mobile phones",
                null
        );

        Category category = new Category();
        category.setId(id);
        category.setName("Phones");
        category.setSlug("phones");
        category.setDescription("Old description");

        CategoryResponse response = new CategoryResponse(
                id,
                "Smartphones",
                "smartphones",
                "Mobile phones",
                null,
                Instant.now(),
                Instant.now()
        );

        when(categoryRepository.findById(id)).thenReturn(Optional.of(category));
        when(slugGenerator.generate("Smartphones")).thenReturn("smartphones");
        when(categoryRepository.existsBySlug("smartphones")).thenReturn(false);
        when(categoryMapper.toResponse(category)).thenReturn(response);

        doAnswer(invocation -> {
            CategoryUpdateRequest updateRequest = invocation.getArgument(0);
            Category target = invocation.getArgument(1);

            target.setName(updateRequest.name());
            target.setDescription(updateRequest.description());

            return null;
        }).when(categoryMapper).updateEntity(request, category);

        CategoryResponse result = categoryService.updateCategory(id, request);

        assertSame(response, result);
        assertEquals("Smartphones", category.getName());
        assertEquals("smartphones", category.getSlug());
        assertEquals("Mobile phones", category.getDescription());
        assertNull(category.getParent());

        verify(categoryRepository).findById(id);
        verify(slugGenerator).generate("Smartphones");
        verify(categoryMapper).updateEntity(request, category);
        verify(categoryMapper).toResponse(category);
    }

    @Test
    void shouldUpdateCategoryParent() {

        Long categoryId = 1L;
        Long oldParentId = 2L;
        Long newParentId = 3L;

        CategoryUpdateRequest request = new CategoryUpdateRequest(
                "Phones",
                "Mobile phones",
                newParentId
        );

        Category category = new Category();
        category.setId(categoryId);
        category.setName("Phones");
        category.setSlug("phones");

        Category oldParent = new Category();
        oldParent.setId(oldParentId);
        oldParent.addChild(category);

        Category newParent = new Category();
        newParent.setId(newParentId);
        newParent.setName("Mobile Devices");

        CategoryResponse response = new CategoryResponse(
                categoryId,
                "Phones",
                "phones",
                "Mobile phones",
                newParentId,
                Instant.now(),
                Instant.now()
        );

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));
        when(categoryRepository.findById(newParentId))
                .thenReturn(Optional.of(newParent));
        when(categoryMapper.toResponse(category)).thenReturn(response);

        doNothing().when(categoryMapper).updateEntity(request, category);

        CategoryResponse result = categoryService.updateCategory(categoryId, request);

        assertSame(response, result);
        assertSame(newParent, category.getParent());
        assertTrue(oldParent.getChildren().isEmpty());
        assertTrue(newParent.getChildren().contains(category));

        verify(categoryRepository).findById(categoryId);
        verify(categoryRepository).findById(newParentId);
        verify(categoryMapper).updateEntity(request, category);
        verify(categoryMapper).toResponse(category);
    }

    @Test
    void shouldRemoveCategoryParent() {

        Long categoryId = 1L;
        Long parentId = 2L;

        CategoryUpdateRequest request = new CategoryUpdateRequest(
                "Phones",
                "Mobile phones",
                null
        );

        Category category = new Category();
        category.setId(categoryId);
        category.setName("Phones");
        category.setSlug("phones");

        Category parent = new Category();
        parent.setId(parentId);
        parent.addChild(category);

        CategoryResponse response = new CategoryResponse(
                categoryId,
                "Phones",
                "phones",
                "Mobile phones",
                null,
                Instant.now(),
                Instant.now()
        );

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));
        when(categoryMapper.toResponse(category)).thenReturn(response);

        doNothing().when(categoryMapper).updateEntity(request, category);

        CategoryResponse result = categoryService.updateCategory(categoryId, request);

        assertSame(response, result);
        assertNull(category.getParent());
        assertTrue(parent.getChildren().isEmpty());

        verify(categoryRepository).findById(categoryId);
        verify(categoryMapper).updateEntity(request, category);
        verify(categoryMapper).toResponse(category);
    }

    @Test
    void shouldThrowExceptionWhenUpdatingCategoryParentToItsDescendant() {

        Long categoryId = 1L;
        Long descendantId = 2L;

        CategoryUpdateRequest request = new CategoryUpdateRequest(
                "Electronics",
                "Electronic devices",
                descendantId
        );

        Category category = new Category();
        category.setId(categoryId);
        category.setName("Electronics");
        category.setSlug("electronics");

        Category descendant = new Category();
        descendant.setId(descendantId);
        descendant.setName("Phones");

        category.addChild(descendant);

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));
        when(categoryRepository.findById(descendantId))
                .thenReturn(Optional.of(descendant));

        doNothing().when(categoryMapper).updateEntity(request, category);

        assertThrows(
                ResourceConflictException.class,
                () -> categoryService.updateCategory(categoryId, request)
        );

        assertSame(category, descendant.getParent());
        assertTrue(category.getChildren().contains(descendant));
        assertNull(category.getParent());

        verify(categoryRepository).findById(categoryId);
        verify(categoryRepository).findById(descendantId);
        verify(categoryMapper).updateEntity(request, category);
        verify(categoryMapper, never()).toResponse(any());
    }

    @Test
    void shouldThrowExceptionWhenUpdatingCategoryParentToItself() {

        Long categoryId = 1L;

        CategoryUpdateRequest request = new CategoryUpdateRequest(
                "Electronics",
                "Electronic devices",
                categoryId
        );

        Category category = new Category();
        category.setId(categoryId);
        category.setName("Electronics");
        category.setSlug("electronics");

        when(categoryRepository.findById(categoryId))
                .thenReturn(Optional.of(category));

        doNothing().when(categoryMapper).updateEntity(request, category);

        assertThrows(
                ResourceConflictException.class,
                () -> categoryService.updateCategory(categoryId, request)
        );

        assertNull(category.getParent());
        assertTrue(category.getChildren().isEmpty());

        verify(categoryRepository, times(2)).findById(categoryId);
        verify(categoryMapper).updateEntity(request, category);
        verify(categoryMapper, never()).toResponse(any());
    }
}