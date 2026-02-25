package com.erp.inventory.controller;

import com.erp.inventory.dto.CreateReplenishmentRequest;
import com.erp.inventory.dto.DeficiencyReportDto;
import com.erp.inventory.dto.InventoryAlertDto;
import com.erp.inventory.dto.LowStockProductDto;
import com.erp.inventory.dto.ReplenishmentRequestDto;
import com.erp.inventory.dto.UpdateReplenishmentStatusRequest;
import com.erp.inventory.service.DeficiencyReportService;
import com.erp.inventory.service.InventoryAlertService;
import com.erp.inventory.service.LowStockService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/inventory")
@CrossOrigin(origins = "*")
public class LowStockController {

    private final LowStockService lowStockService;
    private final DeficiencyReportService deficiencyReportService;
    private final InventoryAlertService inventoryAlertService;

    public LowStockController(LowStockService lowStockService,
                             DeficiencyReportService deficiencyReportService,
                             InventoryAlertService inventoryAlertService) {
        this.lowStockService = lowStockService;
        this.deficiencyReportService = deficiencyReportService;
        this.inventoryAlertService = inventoryAlertService;
    }

    /**
     * Get all products with stock below their threshold.
     * 
     * @param search Optional search term for product name, SKU, or barcode
     * @param categoryId Optional filter by category ID
     * @param locationId Optional filter by location ID
     * @return List of low-stock products
     */
    @GetMapping("/low-stock")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public ResponseEntity<List<LowStockProductDto>> getLowStockProducts(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "locationId", required = false) Integer locationId) {
        
        List<LowStockProductDto> lowStockProducts = lowStockService.getLowStockProducts(search, categoryId, locationId);
        return ResponseEntity.ok(lowStockProducts);
    }

    /**
     * Create a replenishment request for a low-stock product.
     * 
     * @param request The replenishment request details
     * @return The created replenishment request
     */
    @PostMapping("/replenishment-requests")
    @ResponseStatus(HttpStatus.CREATED)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public ResponseEntity<ReplenishmentRequestDto> createReplenishmentRequest(
            @Valid @RequestBody CreateReplenishmentRequest request) {
        
        ReplenishmentRequestDto created = lowStockService.createReplenishmentRequest(request);
        return ResponseEntity.status(HttpStatus.CREATED).body(created);
    }

    /**
     * Check if a product has an open replenishment request.
     * 
     * @param productId The product ID
     * @param locationId Optional location ID
     * @return Object with hasOpenRequest boolean
     */
    @GetMapping("/replenishment-requests/check")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public ResponseEntity<Map<String, Boolean>> checkOpenRequest(
            @RequestParam("productId") Integer productId,
            @RequestParam(value = "locationId", required = false) Integer locationId) {
        
        boolean hasOpen = lowStockService.hasOpenRequest(productId, locationId);
        return ResponseEntity.ok(Map.of("hasOpenRequest", hasOpen));
    }

    /**
     * Update replenishment request status. Allowed transitions:
     * DRAFT/OPEN -> APPROVED | REJECTED | CLOSED | CANCELLED; APPROVED -> SENT; SENT -> RECEIVED.
     */
    @PatchMapping("/replenishment-requests/{id}/status")
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public ResponseEntity<ReplenishmentRequestDto> updateReplenishmentStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateReplenishmentStatusRequest request) {
        ReplenishmentRequestDto updated = lowStockService.updateReplenishmentStatus(id, request.status());
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/deficiency-report")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public DeficiencyReportDto getDeficiencyReport(
            @RequestParam(value = "nearExpiryDays", defaultValue = "90") int nearExpiryDays) {
        return deficiencyReportService.generateReport(nearExpiryDays);
    }

    @GetMapping("/alerts")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public List<InventoryAlertDto> getAlerts(
            @RequestParam(value = "unreadOnly", required = false) Boolean unreadOnly) {
        return inventoryAlertService.getAlerts(unreadOnly);
    }

    @PostMapping("/alerts/refresh")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void refreshAlerts(@RequestParam(value = "nearExpiryDays", defaultValue = "90") int nearExpiryDays) {
        inventoryAlertService.refreshAlerts(nearExpiryDays);
    }

    @PatchMapping("/alerts/{id}/read")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    @PreAuthorize("hasRole('INVENTORY_MANAGER')")
    public void markAlertAsRead(@PathVariable Long id) {
        inventoryAlertService.markAsRead(id);
    }
}

