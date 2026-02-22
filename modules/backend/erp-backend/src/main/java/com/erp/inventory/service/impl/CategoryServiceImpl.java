package com.erp.inventory.service.impl;

import com.erp.inventory.dto.CategoryDto;
import com.erp.inventory.dto.UpsertCategoryRequest;
import com.erp.inventory.entity.Category;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.CategoryMapper;
import com.erp.inventory.repository.CategoryRepository;
import com.erp.inventory.service.CategoryService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class CategoryServiceImpl implements CategoryService {

    private final CategoryRepository categoryRepository;
    private final CategoryMapper categoryMapper;

    public CategoryServiceImpl(CategoryRepository categoryRepository, CategoryMapper categoryMapper) {
        this.categoryRepository = categoryRepository;
        this.categoryMapper = categoryMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<CategoryDto> search(String name) {
        List<Category> categories = (name == null || name.isBlank())
                ? categoryRepository.findAll()
                : categoryRepository.findByNameContainingIgnoreCase(name);
        return categories.stream().map(categoryMapper::toDto).toList();
    }

    @Override
    public CategoryDto create(UpsertCategoryRequest request) {
        Category category = new Category();
        category.setName(request.name());
        category.setDescription(request.description());
        return categoryMapper.toDto(categoryRepository.save(category));
    }

    @Override
    @Transactional(readOnly = true)
    public CategoryDto getCategory(Integer id) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));
        return categoryMapper.toDto(category);
    }

    @Override
    public CategoryDto update(Integer id, UpsertCategoryRequest request) {
        Category category = categoryRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Category not found: " + id));
        category.setName(request.name());
        category.setDescription(request.description());
        return categoryMapper.toDto(categoryRepository.save(category));
    }

    @Override
    public void delete(Integer id) {
        if (!categoryRepository.existsById(id)) {
            throw new NotFoundException("Category not found: " + id);
        }
        categoryRepository.deleteById(id);
    }
}
