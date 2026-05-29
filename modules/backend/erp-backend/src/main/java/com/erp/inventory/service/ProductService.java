package com.erp.inventory.service;

import com.erp.inventory.dto.*;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;

public interface ProductService {

    List<com.erp.common.dto.LookupDto> findAllLookups();

    Page<ProductDto> searchProducts(String filter, Integer categoryId, Boolean isDrug,
                                    Boolean controlledSubstance, Pageable pageable);

    ProductDto createProduct(CreateProductRequest request);

    ProductDto getProduct(Integer productId);

    ProductDto getProductByName(String name);

    ProductDetailDto getProductDetail(Integer productId);

    ProductDto updateProduct(Integer productId, UpdateProductRequest request);

    void deleteProduct(Integer productId);

    List<CategorySummaryDto> getCategories(Integer productId);

    void addCategory(Integer productId, Integer categoryId);

    void removeCategory(Integer productId, Integer categoryId);

    List<ProductIngredientDto> getIngredients(Integer productId);

    void addOrUpdateIngredient(Integer productId, Integer ingredientId, Integer amount);

    void removeIngredient(Integer productId, Integer ingredientId);
}
