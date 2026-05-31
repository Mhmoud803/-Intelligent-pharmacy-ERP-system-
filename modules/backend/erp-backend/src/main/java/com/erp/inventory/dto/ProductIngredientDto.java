package com.erp.inventory.dto;

import java.util.UUID;

public record ProductIngredientDto(
        Integer ingredientId,
        String ingredientName,
        Integer amount
) {
}


