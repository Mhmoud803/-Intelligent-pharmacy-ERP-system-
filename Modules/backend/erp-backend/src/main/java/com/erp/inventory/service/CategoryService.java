package com.erp.inventory.service;

import com.erp.inventory.dto.CategoryDto;
import com.erp.inventory.dto.UpsertCategoryRequest;

import java.util.List;

public interface CategoryService {

    List<CategoryDto> search(String name);

    CategoryDto create(UpsertCategoryRequest request);

    CategoryDto getCategory(Integer id);

    CategoryDto update(Integer id, UpsertCategoryRequest request);

    void delete(Integer id);
}
