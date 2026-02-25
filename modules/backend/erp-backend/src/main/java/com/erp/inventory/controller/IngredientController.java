package com.erp.inventory.controller;

import com.erp.inventory.dto.IngredientDto;
import com.erp.inventory.dto.UpsertIngredientRequest;
import com.erp.inventory.service.IngredientService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/ingredients")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class IngredientController {

    private final IngredientService ingredientService;

    public IngredientController(IngredientService ingredientService) {
        this.ingredientService = ingredientService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<IngredientDto> searchIngredients(
            @RequestParam(value = "name", required = false) String name,
            @RequestParam(value = "active", required = false) Boolean active) {
        return ingredientService.search(name, active);
    }

    @GetMapping("/{ingredientId}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public IngredientDto getIngredient(@PathVariable Integer ingredientId) {
        return ingredientService.getIngredient(ingredientId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public IngredientDto createIngredient(@Valid @RequestBody UpsertIngredientRequest request) {
        return ingredientService.create(request);
    }

    @PatchMapping("/{ingredientId}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public IngredientDto updateIngredient(@PathVariable Integer ingredientId,
            @Valid @RequestBody UpsertIngredientRequest request) {
        return ingredientService.update(ingredientId, request);
    }

    @DeleteMapping("/{ingredientId}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteIngredient(@PathVariable Integer ingredientId) {
        ingredientService.delete(ingredientId);
    }
}
