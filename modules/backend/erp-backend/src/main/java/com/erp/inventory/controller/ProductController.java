package com.erp.inventory.controller;

import com.erp.inventory.dto.ProductDetailDto;
import com.erp.inventory.dto.ProductDto;
import com.erp.inventory.dto.CreateProductRequest;
import com.erp.inventory.dto.UpdateProductRequest;
import com.erp.inventory.dto.CategorySummaryDto;
import com.erp.inventory.dto.AttachCategoryRequest;
import com.erp.inventory.dto.ProductIngredientDto;
import com.erp.inventory.dto.UpsertProductIngredientRequest;
import com.erp.inventory.service.ProductService;
import jakarta.validation.Valid;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/products")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public Page<ProductDto> searchProducts(
            @RequestParam(value = "filter", required = false) String filter,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "isDrug", required = false) Boolean isDrug,
            @RequestParam(value = "controlledSubstance", required = false) Boolean controlledSubstance,
            @RequestParam(value = "page", defaultValue = "0") int page,
            @RequestParam(value = "size", defaultValue = "20") int size,
            @RequestParam(value = "sort", defaultValue = "name,asc") String sort) {

        String[] sortParts = sort.split(",");
        String sortField = sortParts[0];
        Sort.Direction direction = sortParts.length > 1 && "desc".equalsIgnoreCase(sortParts[1])
                ? Sort.Direction.DESC
                : Sort.Direction.ASC;

        Pageable pageable = PageRequest.of(page, size, Sort.by(direction, sortField));
        return productService.searchProducts(filter, categoryId, isDrug, controlledSubstance, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public ProductDto createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.createProduct(request);
    }

    @GetMapping("/by-name")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public ProductDto getProductByName(@RequestParam String name) {
        return productService.getProductByName(name);
    }

    @GetMapping("/{productId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public ProductDto getProduct(@PathVariable Integer productId) {
        return productService.getProduct(productId);
    }

    @GetMapping("/{productId}/detail")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public ProductDetailDto getProductDetail(@PathVariable Integer productId) {
        return productService.getProductDetail(productId);
    }

    @PatchMapping("/{productId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public ProductDto updateProduct(@PathVariable Integer productId,
            @Valid @RequestBody UpdateProductRequest request) {
        return productService.updateProduct(productId, request);
    }

    @DeleteMapping("/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteProduct(@PathVariable Integer productId) {
        productService.deleteProduct(productId);
    }

    @GetMapping("/{productId}/categories")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<CategorySummaryDto> getProductCategories(@PathVariable Integer productId) {
        return productService.getCategories(productId);
    }

    @PostMapping("/{productId}/categories")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void addProductCategory(@PathVariable Integer productId,
            @Valid @RequestBody AttachCategoryRequest request) {
        productService.addCategory(productId, request.categoryId());
    }

    @DeleteMapping("/{productId}/categories/{catId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void removeProductCategory(@PathVariable Integer productId,
            @PathVariable Integer catId) {
        productService.removeCategory(productId, catId);
    }

    @GetMapping("/{productId}/ingredients")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<ProductIngredientDto> getProductIngredients(@PathVariable Integer productId) {
        return productService.getIngredients(productId);
    }

    @PostMapping("/{productId}/ingredients")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void addOrUpdateProductIngredient(@PathVariable Integer productId,
            @Valid @RequestBody UpsertProductIngredientRequest request) {
        productService.addOrUpdateIngredient(productId, request.ingredientId(), request.amount());
    }

    @PatchMapping("/{productId}/ingredients/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void updateProductIngredient(@PathVariable Integer productId,
            @PathVariable Integer ingredientId,
            @Valid @RequestBody UpsertProductIngredientRequest request) {
        productService.addOrUpdateIngredient(productId, ingredientId, request.amount());
    }

    @DeleteMapping("/{productId}/ingredients/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteProductIngredient(@PathVariable Integer productId,
            @PathVariable Integer ingredientId) {
        productService.removeIngredient(productId, ingredientId);
    }
}
