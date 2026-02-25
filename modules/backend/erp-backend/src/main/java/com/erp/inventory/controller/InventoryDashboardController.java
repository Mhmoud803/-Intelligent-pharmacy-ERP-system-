package com.erp.inventory.controller;

import com.erp.inventory.dto.InventoryDashboardDto;
import com.erp.inventory.service.InventoryDashboardService;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/inventory/dashboard")
@CrossOrigin(origins = "*")
public class InventoryDashboardController {

    private final InventoryDashboardService dashboardService;

    public InventoryDashboardController(InventoryDashboardService dashboardService) {
        this.dashboardService = dashboardService;
    }

    @GetMapping("/stats")
    @PreAuthorize("hasAnyRole('INVENTORY_VIEW','INVENTORY_MANAGER')")
    public InventoryDashboardDto getStats(
            @RequestParam(value = "nearExpiryDays", defaultValue = "90") int nearExpiryDays) {
        if (nearExpiryDays <= 0 || nearExpiryDays > 365) {
            nearExpiryDays = 90;
        }
        return dashboardService.getDashboardStats(nearExpiryDays);
    }
}
