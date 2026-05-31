package com.erp.inventory.controller;

import com.erp.inventory.dto.StockLevelDto;
import com.erp.inventory.dto.UpsertStockLevelRequest;
import com.erp.inventory.service.StockLevelService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/inventory/stock-levels")
@org.springframework.web.bind.annotation.CrossOrigin(origins = "*")
public class StockLevelController {

    private final StockLevelService stockLevelService;

    public StockLevelController(StockLevelService stockLevelService) {
        this.stockLevelService = stockLevelService;
    }

    @GetMapping
    public List<StockLevelDto> searchStockLevels(
            @RequestParam(value = "productId", required = false) UUID productId,
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        return stockLevelService.search(productId, locationId);
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public StockLevelDto createStockLevel(@Valid @RequestBody UpsertStockLevelRequest request) {
        return stockLevelService.create(request);
    }

    @GetMapping("/{id}")
    public StockLevelDto getStockLevel(@PathVariable UUID id) {
        return stockLevelService.getStockLevel(id);
    }

    @PatchMapping("/{id}")
    public StockLevelDto updateStockLevel(@PathVariable UUID id,
            @Valid @RequestBody UpsertStockLevelRequest request) {
        return stockLevelService.update(id, request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void deleteStockLevel(@PathVariable UUID id) {
        stockLevelService.delete(id);
    }
}
