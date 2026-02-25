package com.erp.inventory.mapper;

import com.erp.inventory.dto.CategoryDto;
import com.erp.inventory.entity.Category;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class CategoryMapperTest {

    private CategoryMapper mapper;

    @BeforeEach
    void setUp() {
        mapper = new CategoryMapper();
    }

    @Test
    void toDto_returnsNull_whenEntityIsNull() {
        assertThat(mapper.toDto(null)).isNull();
    }

    @Test
    void toDto_mapsAllFields() {
        Category entity = new Category();
        entity.setId(1);
        entity.setName("Vitamins");
        entity.setDescription("Dietary supplements");

        CategoryDto dto = mapper.toDto(entity);

        assertThat(dto).isNotNull();
        assertThat(dto.id()).isEqualTo(1);
        assertThat(dto.name()).isEqualTo("Vitamins");
        assertThat(dto.description()).isEqualTo("Dietary supplements");
    }
}
