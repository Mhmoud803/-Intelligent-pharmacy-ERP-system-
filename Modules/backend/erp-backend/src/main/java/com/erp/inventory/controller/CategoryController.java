package com.erp.inventory.controller;

import com.erp.inventory.dto.CategoryDto;
import com.erp.inventory.dto.UpsertCategoryRequest;
import com.erp.inventory.service.CategoryService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/categories")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class CategoryController {

    private final CategoryService categoryService;

    public CategoryController(CategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<CategoryDto> searchCategories(
            @RequestParam(value = "name", required = false) String name) {
        return categoryService.search(name);
    }

    @GetMapping("/{catId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public CategoryDto getCategory(@PathVariable Integer catId) {
        return categoryService.getCategory(catId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public CategoryDto createCategory(@Valid @RequestBody UpsertCategoryRequest request) {
        return categoryService.create(request);
    }

    @PatchMapping("/{catId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public CategoryDto updateCategory(@PathVariable Integer catId,
            @Valid @RequestBody UpsertCategoryRequest request) {
        return categoryService.update(catId, request);
    }

    @DeleteMapping("/{catId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteCategory(@PathVariable Integer catId) {
        categoryService.delete(catId);
    }
}
