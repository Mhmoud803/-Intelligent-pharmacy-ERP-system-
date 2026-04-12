package com.erp.inventory.service;

import com.erp.inventory.dto.IngredientDto;
import com.erp.inventory.dto.UpsertIngredientRequest;

import java.util.List;

public interface IngredientService {

    List<IngredientDto> search(String name, Boolean active);

    IngredientDto create(UpsertIngredientRequest request);

    IngredientDto getIngredient(Integer id);

    IngredientDto update(Integer id, UpsertIngredientRequest request);

    void delete(Integer id);
}
