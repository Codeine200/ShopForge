package com.shopforge.catalog.controller;

import com.shopforge.catalog.dto.category.CategoryCreateRequest;
import com.shopforge.catalog.dto.category.CategoryResponse;
import com.shopforge.catalog.dto.category.CategoryTreeResponse;
import com.shopforge.catalog.exception.ResourceNotFoundException;
import com.shopforge.catalog.service.CategoryService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import com.shopforge.catalog.exception.ResourceConflictException;

import static org.mockito.Mockito.doThrow;

@WebMvcTest(CategoryController.class)
class CategoryControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private CategoryService categoryService;

    @Test
    void shouldReturnCategoryById() throws Exception {
        CategoryResponse response = new CategoryResponse(
                1L,
                "Smartphones",
                "smartphones",
                "Smartphones category",
                null,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
        );

        when(categoryService.getCategoryById(1L))
                .thenReturn(response);

        mockMvc.perform(get("/api/v1/categories/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Smartphones"))
                .andExpect(jsonPath("$.slug").value("smartphones"))
                .andExpect(jsonPath("$.description").value("Smartphones category"))
                .andExpect(jsonPath("$.parentId").doesNotExist());

        verify(categoryService).getCategoryById(1L);
    }

    @Test
    void shouldReturnNotFoundWhenCategoryDoesNotExist() throws Exception {
        when(categoryService.getCategoryById(999L))
                .thenThrow(new ResourceNotFoundException("Category not found"));

        mockMvc.perform(get("/api/v1/categories/999"))
                .andExpect(status().isNotFound())
                .andExpect(content().string("Category not found"));

        verify(categoryService).getCategoryById(999L);
    }

    @Test
    void shouldReturnAllCategories() throws Exception {
        List<CategoryResponse> categories = List.of(
                new CategoryResponse(
                        1L,
                        "Smartphones",
                        "smartphones",
                        "Smartphones category",
                        null,
                        Instant.parse("2026-01-01T10:00:00Z"),
                        Instant.parse("2026-01-01T10:00:00Z")
                ),
                new CategoryResponse(
                        2L,
                        "Laptops",
                        "laptops",
                        "Laptops category",
                        null,
                        Instant.parse("2026-01-01T11:00:00Z"),
                        Instant.parse("2026-01-01T11:00:00Z")
                )
        );

        when(categoryService.getAllCategories()).thenReturn(categories);

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2))
                .andExpect(jsonPath("$[0].id").value(1))
                .andExpect(jsonPath("$[0].name").value("Smartphones"))
                .andExpect(jsonPath("$[1].id").value(2))
                .andExpect(jsonPath("$[1].name").value("Laptops"));

        verify(categoryService).getAllCategories();
    }

    @Test
    void shouldReturnEmptyListWhenNoCategoriesExist() throws Exception {
        when(categoryService.getAllCategories()).thenReturn(List.of());

        mockMvc.perform(get("/api/v1/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(0));

        verify(categoryService).getAllCategories();
    }

    @Test
    void shouldReturnCategoryTree() throws Exception {
        List<CategoryTreeResponse> tree = List.of(
                new CategoryTreeResponse(
                        1L,
                        "Electronics",
                        "electronics",
                        List.of(
                                new CategoryTreeResponse(
                                        2L,
                                        "Smartphones",
                                        "smartphones",
                                        List.of(
                                                new CategoryTreeResponse(
                                                        3L,
                                                        "Android",
                                                        "android",
                                                        List.of()
                                                )
                                        )
                                )
                        )
                )
        );

        when(categoryService.getCategoryTree()).thenReturn(tree);

        mockMvc.perform(get("/api/v1/categories/tree"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].name").value("Electronics"))
                .andExpect(jsonPath("$[0].children.length()").value(1))
                .andExpect(jsonPath("$[0].children[0].name").value("Smartphones"))
                .andExpect(jsonPath("$[0].children[0].children.length()").value(1))
                .andExpect(jsonPath("$[0].children[0].children[0].name").value("Android"))
                .andExpect(jsonPath("$[0].children[0].children[0].children.length()").value(0));

        verify(categoryService).getCategoryTree();
    }

    @Test
    void shouldCreateCategory() throws Exception {
        CategoryResponse response = new CategoryResponse(
                1L,
                "Smartphones",
                "smartphones",
                "Smartphones category",
                null,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
        );

        when(categoryService.createCategory(any(CategoryCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Smartphones",
                                "description": "Smartphones category"
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.name").value("Smartphones"))
                .andExpect(jsonPath("$.slug").value("smartphones"))
                .andExpect(jsonPath("$.description").value("Smartphones category"));

        verify(categoryService).createCategory(
                argThat(request ->
                        request.name().equals("Smartphones")
                                && request.description().equals("Smartphones category")
                                && request.parentId() == null
                )
        );
    }

    @Test
    void shouldReturnBadRequestWhenCategoryNameIsBlank() throws Exception {
        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "   ",
                                "description": "Some description"
                            }
                            """))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(org.hamcrest.Matchers.containsString("name")));

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldReturnBadRequestWhenCategoryNameExceedsMaxLength() throws Exception {
        String name = "a".repeat(256);

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "%s"
                            }
                            """.formatted(name)))
                .andExpect(status().isBadRequest())
                .andExpect(content().string(
                        org.hamcrest.Matchers.containsString("name")
                ));

        verifyNoInteractions(categoryService);
    }

    @Test
    void shouldDeleteCategory() throws Exception {
        mockMvc.perform(delete("/api/v1/categories/1"))
                .andExpect(status().isNoContent())
                .andExpect(content().string(""));

        verify(categoryService).deleteCategory(1L);
    }

    @Test
    void shouldReturnConflictWhenCategoryCannotBeDeleted() throws Exception {
        doThrow(new ResourceConflictException("Category has products"))
                .when(categoryService).deleteCategory(1L);

        mockMvc.perform(delete("/api/v1/categories/1"))
                .andExpect(status().isConflict())
                .andExpect(content().string(""));

        verify(categoryService).deleteCategory(1L);
    }
    @Test
    void shouldCreateChildCategory() throws Exception {
        CategoryResponse response = new CategoryResponse(
                2L,
                "Android",
                "android",
                "Android smartphones",
                1L,
                Instant.parse("2026-01-01T10:00:00Z"),
                Instant.parse("2026-01-01T10:00:00Z")
        );

        when(categoryService.createCategory(any(CategoryCreateRequest.class)))
                .thenReturn(response);

        mockMvc.perform(post("/api/v1/categories")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                            {
                                "name": "Android",
                                "description": "Android smartphones",
                                "parentId": 1
                            }
                            """))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.id").value(2))
                .andExpect(jsonPath("$.name").value("Android"))
                .andExpect(jsonPath("$.parentId").value(1));

        verify(categoryService).createCategory(
                argThat(request ->
                        request.name().equals("Android")
                                && request.parentId().equals(1L)
                )
        );
    }
}