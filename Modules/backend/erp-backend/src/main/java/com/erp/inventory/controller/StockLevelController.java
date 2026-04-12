package com.erp.inventory.controller;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;
import com.erp.inventory.service.StockLevelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/stock-levels")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class StockLevelController {

    private final StockLevelService stockLevelService;

    public StockLevelController(StockLevelService stockLevelService) {
        this.stockLevelService = stockLevelService;
    }

    @GetMapping
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<StockLevelDto> searchStockLevels(
            @RequestParam(value = "productId", required = false) Integer productId,
            @RequestParam(value = "locationId", required = false) Integer locationId) {
        return stockLevelService.search(productId, locationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public StockLevelDto createStockLevel(@Valid @RequestBody UpsertStockLevelRequest request) {
        return stockLevelService.create(request);
    }

    @GetMapping("/{id}")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public StockLevelDto getStockLevel(@PathVariable Integer id) {
        return stockLevelService.getStockLevel(id);
    }

    @PatchMapping("/{id}")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public StockLevelDto updateStockLevel(@PathVariable Integer id,
            @Valid @RequestBody UpsertStockLevelRequest request) {
        return stockLevelService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void deleteStockLevel(@PathVariable Integer id) {
        stockLevelService.delete(id);
    }
}
