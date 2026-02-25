package com.erp.inventory.mapper;

import com.erp.inventory.dto.IngredientDto;
import com.erp.inventory.entity.Ingredient;
import org.springframework.stereotype.Component;

@Component
public class IngredientMapper {

    public IngredientDto toDto(Ingredient entity) {
        if (entity == null) return null;
        return new IngredientDto(
                entity.getId(),
                entity.getName(),
                entity.getDescription(),
                entity.getActive()
        );
    }
}
