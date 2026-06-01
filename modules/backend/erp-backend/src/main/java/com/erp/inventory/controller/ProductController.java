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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/products")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/lookup")
    public java.util.List<com.erp.common.dto.UUIDLookupDto> getProductLookups() {
        return productService.findAllLookups();
    }

    @GetMapping
    public Page<ProductDto> searchProducts(
            @RequestParam(value = "search", required = false) String search,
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
        return productService.searchProducts(search, categoryId, isDrug, controlledSubstance, pageable);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @org.springframework.security.access.prepost.PreAuthorize("hasAnyRole('ADMIN', 'WAREHOUSE_MANAGER')")
    public ProductDto createProduct(@Valid @RequestBody CreateProductRequest request) {
        return productService.createProduct(request);
    }

    @GetMapping("/by-name")
    public ProductDto getProductByName(@RequestParam String name) {
        return productService.getProductByName(name);
    }

    @GetMapping("/{productId}")
    public ProductDto getProduct(@PathVariable UUID productId) {
        return productService.getProduct(productId);
    }

    @GetMapping("/{productId}/detail")
    public ProductDetailDto getProductDetail(@PathVariable UUID productId) {
        return productService.getProductDetail(productId);
    }

    @PatchMapping("/{productId}")
    public ProductDto updateProduct(@PathVariable UUID productId,
            @Valid @RequestBody UpdateProductRequest request) {
        return productService.updateProduct(productId, request);
    }

    @DeleteMapping("/{productId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProduct(@PathVariable UUID productId) {
        productService.deleteProduct(productId);
    }

    @GetMapping("/{productId}/categories")
    public List<CategorySummaryDto> getProductCategories(@PathVariable UUID productId) {
        return productService.getCategories(productId);
    }

    @PostMapping("/{productId}/categories")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addProductCategory(@PathVariable UUID productId,
            @Valid @RequestBody AttachCategoryRequest request) {
        productService.addCategory(productId, request.categoryId());
    }

    @DeleteMapping("/{productId}/categories/{catId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void removeProductCategory(@PathVariable UUID productId,
            @PathVariable Integer catId) {
        productService.removeCategory(productId, catId);
    }

    @GetMapping("/{productId}/ingredients")
    public List<ProductIngredientDto> getProductIngredients(@PathVariable UUID productId) {
        return productService.getIngredients(productId);
    }

    @PostMapping("/{productId}/ingredients")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void addOrUpdateProductIngredient(@PathVariable UUID productId,
            @Valid @RequestBody UpsertProductIngredientRequest request) {
        productService.addOrUpdateIngredient(productId, request.ingredientId(), request.amount());
    }

    @PatchMapping("/{productId}/ingredients/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void updateProductIngredient(@PathVariable UUID productId,
            @PathVariable Integer ingredientId,
            @Valid @RequestBody UpsertProductIngredientRequest request) {
        productService.addOrUpdateIngredient(productId, ingredientId, request.amount());
    }

    @DeleteMapping("/{productId}/ingredients/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteProductIngredient(@PathVariable UUID productId,
            @PathVariable Integer ingredientId) {
        productService.removeIngredient(productId, ingredientId);
    }
}
