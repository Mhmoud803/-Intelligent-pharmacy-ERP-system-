package com.erp.inventory.controller;

import com.erp.inventory.dto.IngredientDto;
import com.erp.inventory.dto.UpsertIngredientRequest;
import com.erp.inventory.service.IngredientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/inventory/ingredients")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @GetMapping
    public List<IngredientDto> searchIngredients(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "active", required = false) Boolean active) {
        return ingredientService.search(name, active);
    }

    @GetMapping("/{ingredientId}")
    public IngredientDto getIngredient(@PathVariable Integer ingredientId) {
        return ingredientService.getIngredient(ingredientId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public IngredientDto createIngredient(@Valid @RequestBody UpsertIngredientRequest request) {
        return ingredientService.create(request);
    }

    @PatchMapping("/{ingredientId}")
    public IngredientDto updateIngredient(@PathVariable Integer ingredientId,
            @Valid @RequestBody UpsertIngredientRequest request) {
        return ingredientService.update(ingredientId, request);
    }

    @DeleteMapping("/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteIngredient(@PathVariable Integer ingredientId) {
        ingredientService.delete(ingredientId);
    }
}
