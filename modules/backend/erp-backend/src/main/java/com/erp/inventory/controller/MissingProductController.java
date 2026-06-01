package com.erp.inventory.controller;

import com.erp.inventory.dto.MissingProductLogDto;
import com.erp.inventory.dto.MissingProductRequestDto;
import com.erp.inventory.service.MissingProductService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@CrossOrigin(origins = "*")
public class MissingProductController {

    private final MissingProductService missingProductService;

    public MissingProductController(MissingProductService missingProductService) {
        this.missingProductService = missingProductService;
    }

    /**
     * Endpoint for POS to log missing products
     */
    @PostMapping("/api/pos/missing-items")
    @ResponseStatus(HttpStatus.CREATED)
    public ResponseEntity<MissingProductLogDto> logMissingItem(@Valid @RequestBody MissingProductRequestDto request) {
        MissingProductLogDto dto = missingProductService.logMissingProduct(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(dto);
    }

    /**
     * Endpoint for Inventory to fetch pending missing items
     */
    @GetMapping("/api/inventory/missing-items/pending")
    public ResponseEntity<List<MissingProductLogDto>> getPendingMissingItems(
            @RequestParam(value = "locationId", required = true) UUID locationId) {
        List<MissingProductLogDto> pending = missingProductService.getPendingMissingProducts(locationId);
        return ResponseEntity.ok(pending);
    }

    /**
     * Endpoint for Inventory to mark a missing item as resolved after creation
     */
    @PutMapping("/api/inventory/missing-items/{id}/resolve")
    public ResponseEntity<MissingProductLogDto> resolveMissingItem(
            @PathVariable Integer id,
            @RequestParam(required = false) UUID productId,
            @RequestParam(required = false) UUID defaultLocationId) {
        MissingProductLogDto dto = missingProductService.resolveMissingProduct(id, productId, defaultLocationId);
        return ResponseEntity.ok(dto);
    }
}
