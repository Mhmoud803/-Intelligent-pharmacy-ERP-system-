package com.erp.inventory.service.impl;

import com.erp.inventory.dto.CategoryDto;
import com.erp.inventory.dto.UpsertCategoryRequest;
import com.erp.inventory.entity.Category;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.CategoryMapper;
import com.erp.inventory.repository.CategoryRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class CategoryServiceImplTest {

    @Mock
    private CategoryRepository categoryRepository;

    @Mock
    private CategoryMapper categoryMapper;

    @InjectMocks
    private CategoryServiceImpl categoryService;

    @Test
    void search_returnsAll_whenNameIsBlank() {
        Category cat = new Category();
        cat.setId(1);
        cat.setName("Medication");
        when(categoryRepository.findAll()).thenReturn(List.of(cat));
        when(categoryMapper.toDto(any(Category.class))).thenReturn(new CategoryDto(1, "Medication", null));

        List<CategoryDto> result = categoryService.search(null);

        assertThat(result).hasSize(1);
        assertThat(result.get(0).name()).isEqualTo("Medication");
    }

    @Test
    void getCategory_throwsNotFound_whenMissing() {
        when(categoryRepository.findById(999)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> categoryService.getCategory(999))
                .isInstanceOf(NotFoundException.class)
                .hasMessageContaining("999");
    }

    @Test
    void create_persistsAndReturnsDto() {
        UpsertCategoryRequest request = new UpsertCategoryRequest("New Cat", "Desc");
        Category saved = new Category();
        saved.setId(1);
        saved.setName("New Cat");
        saved.setDescription("Desc");
        when(categoryRepository.save(any(Category.class))).thenReturn(saved);
        when(categoryMapper.toDto(saved)).thenReturn(new CategoryDto(1, "New Cat", "Desc"));

        CategoryDto result = categoryService.create(request);

        assertThat(result.id()).isEqualTo(1);
        assertThat(result.name()).isEqualTo("New Cat");
        verify(categoryRepository).save(any(Category.class));
    }

    @Test
    void delete_throwsNotFound_whenIdDoesNotExist() {
        when(categoryRepository.existsById(999)).thenReturn(false);

        assertThatThrownBy(() -> categoryService.delete(999))
                .isInstanceOf(NotFoundException.class);
        verify(categoryRepository).existsById(999);
    }

    @Test
    void delete_deletes_whenExists() {
        when(categoryRepository.existsById(1)).thenReturn(true);

        categoryService.delete(1);

        verify(categoryRepository).deleteById(1);
    }
}
