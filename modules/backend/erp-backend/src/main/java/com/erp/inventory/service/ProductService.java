package com.erp.inventory.service;

import com.erp.inventory.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.UUID;

public interface ProductService {

    List<com.erp.common.dto.UUIDLookupDto> findAllLookups();

    Page<ProductDto> searchProducts(String filter, Integer categoryId, Boolean isDrug,
                                    Boolean controlledSubstance, Pageable pageable);

    ProductDto createProduct(CreateProductRequest request);

    ProductDto getProduct(UUID productId);

    ProductDto getProductByName(String name);

    ProductDetailDto getProductDetail(UUID productId);

    ProductDto updateProduct(UUID productId, UpdateProductRequest request);

    void deleteProduct(UUID productId);

    List<CategorySummaryDto> getCategories(UUID productId);

    void addCategory(UUID productId, Integer categoryId);

    void removeCategory(UUID productId, Integer categoryId);

    List<ProductIngredientDto> getIngredients(UUID productId);

    void addOrUpdateIngredient(UUID productId, Integer ingredientId, Integer amount);

    void removeIngredient(UUID productId, Integer ingredientId);
}
