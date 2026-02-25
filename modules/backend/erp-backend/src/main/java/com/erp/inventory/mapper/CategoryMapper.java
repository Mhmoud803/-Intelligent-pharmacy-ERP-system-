package com.erp.inventory.mapper;

import com.erp.inventory.dto.CategoryDto;
import com.erp.inventory.entity.Category;
import org.springframework.stereotype.Component;

@Component
public class CategoryMapper {

    public CategoryDto toDto(Category entity) {
        if (entity == null) return null;
        return new CategoryDto(
                entity.getId(),
                entity.getName(),
                entity.getDescription()
        );
    }
}
