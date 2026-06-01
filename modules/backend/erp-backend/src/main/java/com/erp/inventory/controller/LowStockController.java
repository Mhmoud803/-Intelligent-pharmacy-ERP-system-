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
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.Map;
import java.util.UUID;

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
    public ResponseEntity<List<LowStockProductDto>> getLowStockProducts(
            @RequestParam(value = "search", required = false) String search,
            @RequestParam(value = "categoryId", required = false) Integer categoryId,
            @RequestParam(value = "locationId", required = true) UUID locationId) {
        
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
    public ResponseEntity<Map<String, Boolean>> checkOpenRequest(
            @RequestParam("productId") UUID productId,
            @RequestParam(value = "locationId", required = false) UUID locationId) {
        
        boolean hasOpen = lowStockService.hasOpenRequest(productId, locationId);
        return ResponseEntity.ok(Map.of("hasOpenRequest", hasOpen));
    }

    /**
     * Update replenishment request status. Allowed transitions:
     * DRAFT/OPEN -> APPROVED | REJECTED | CLOSED | CANCELLED; APPROVED -> SENT; SENT -> RECEIVED.
     */
    @PatchMapping("/replenishment-requests/{id}/status")
    public ResponseEntity<ReplenishmentRequestDto> updateReplenishmentStatus(
            @PathVariable Long id,
            @Valid @RequestBody UpdateReplenishmentStatusRequest request) {
        ReplenishmentRequestDto updated = lowStockService.updateReplenishmentStatus(id, request.status());
        return ResponseEntity.ok(updated);
    }

    @GetMapping("/deficiency-report")
    public DeficiencyReportDto getDeficiencyReport(
            @RequestParam(value = "locationId", required = true) UUID locationId,
            @RequestParam(value = "nearExpiryDays", defaultValue = "90") int nearExpiryDays) {
        return deficiencyReportService.generateReport(locationId, nearExpiryDays);
    }

    @GetMapping("/alerts")
    public List<InventoryAlertDto> getAlerts(
            @RequestParam(value = "locationId", required = true) UUID locationId,
            @RequestParam(value = "unreadOnly", required = false) Boolean unreadOnly) {
        return inventoryAlertService.getAlerts(locationId, unreadOnly);
    }

    @PostMapping("/alerts/sync")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void refreshAlerts(
            @RequestParam(value = "locationId", required = true) UUID locationId,
            @RequestParam(value = "nearExpiryDays", defaultValue = "90") int nearExpiryDays) {
        inventoryAlertService.refreshAlerts(locationId, nearExpiryDays);
    }

    @PostMapping("/alerts/pos-demand")
    @ResponseStatus(HttpStatus.CREATED)
    public void createPosDemandAlert(@Valid @RequestBody com.erp.inventory.dto.PosDemandAlertRequest request) {
        inventoryAlertService.createUrgentPosAlert(request.locationId(), request.productId(), request.missingQty());
    }

    @PatchMapping("/alerts/{id}/read-status")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void markAlertAsRead(@PathVariable java.util.UUID id) {
        inventoryAlertService.markAsRead(id);
    }
}
