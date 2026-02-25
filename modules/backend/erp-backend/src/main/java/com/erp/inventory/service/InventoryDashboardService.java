package com.erp.inventory.service;

import com.erp.inventory.dto.InventoryDashboardDto;

public interface InventoryDashboardService {

    InventoryDashboardDto getDashboardStats(int nearExpiryDays);
}
