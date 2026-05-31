package com.erp.inventory.repository;

import com.erp.inventory.entity.ProductIngredient;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

import java.util.UUID;

public interface ProductIngredientRepository extends JpaRepository<ProductIngredient, Integer> {

    List<ProductIngredient> findByProduct_Id(UUID productId);

    void deleteByProduct_IdAndIngredient_Id(UUID productId, Integer ingredientId);
}


