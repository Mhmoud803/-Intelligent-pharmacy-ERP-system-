package com.erp.inventory.controller;

import com.erp.inventory.dto.TrackProductRequest;
import com.erp.inventory.service.LocalStockService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory/local-stock")
@RequiredArgsConstructor
@CrossOrigin(origins = "*", maxAge = 3600)
public class LocalStockController {

    private final LocalStockService localStockService;

    @PostMapping("/track")
    @PreAuthorize("hasAnyRole('INVENTORY_MANAGER', 'PHARMACIST', 'ADMIN')")
    public ResponseEntity<Void> trackProduct(@Valid @RequestBody TrackProductRequest request) {
        localStockService.trackProduct(request);
        return ResponseEntity.ok().build();
    }
}
