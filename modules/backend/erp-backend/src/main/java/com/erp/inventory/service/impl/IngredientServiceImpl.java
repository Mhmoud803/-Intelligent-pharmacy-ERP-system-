package com.erp.inventory.service.impl;

import com.erp.inventory.dto.IngredientDto;
import com.erp.inventory.dto.UpsertIngredientRequest;
import com.erp.inventory.entity.Ingredient;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.mapper.IngredientMapper;
import com.erp.inventory.repository.IngredientRepository;
import com.erp.inventory.service.IngredientService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@Transactional
public class IngredientServiceImpl implements IngredientService {

    private final IngredientRepository ingredientRepository;
    private final IngredientMapper ingredientMapper;

    public IngredientServiceImpl(IngredientRepository ingredientRepository, IngredientMapper ingredientMapper) {
        this.ingredientRepository = ingredientRepository;
        this.ingredientMapper = ingredientMapper;
    }

    @Override
    @Transactional(readOnly = true)
    public List<IngredientDto> search(String name, Boolean active) {
        List<Ingredient> ingredients;
        if ((name == null || name.isBlank()) && active == null) {
            ingredients = ingredientRepository.findAll();
        } else if (active == null) {
            ingredients = ingredientRepository.findByNameContainingIgnoreCase(name);
        } else {
            ingredients = ingredientRepository.findByNameContainingIgnoreCaseAndActive(
                    name == null ? "" : name, active);
        }
        return ingredients.stream().map(ingredientMapper::toDto).toList();
    }

    @Override
    public IngredientDto create(UpsertIngredientRequest request) {
        Ingredient ingredient = new Ingredient();
        ingredient.setName(request.name());
        ingredient.setDescription(request.description());
        ingredient.setActive(request.active() != null ? request.active() : Boolean.TRUE);
        return ingredientMapper.toDto(ingredientRepository.save(ingredient));
    }

    @Override
    @Transactional(readOnly = true)
    public IngredientDto getIngredient(Integer id) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ingredient not found: " + id));
        return ingredientMapper.toDto(ingredient);
    }

    @Override
    public IngredientDto update(Integer id, UpsertIngredientRequest request) {
        Ingredient ingredient = ingredientRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Ingredient not found: " + id));
        ingredient.setName(request.name());
        ingredient.setDescription(request.description());
        if (request.active() != null) ingredient.setActive(request.active());
        return ingredientMapper.toDto(ingredientRepository.save(ingredient));
    }

    @Override
    public void delete(Integer id) {
        if (!ingredientRepository.existsById(id)) {
            throw new NotFoundException("Ingredient not found: " + id);
        }
        ingredientRepository.deleteById(id);
    }
}
