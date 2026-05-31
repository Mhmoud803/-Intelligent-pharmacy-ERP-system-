package com.erp.inventory.service.impl;

import com.erp.inventory.dto.InventoryDashboardDto;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.service.InventoryDashboardService;
import com.erp.inventory.service.LowStockService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;

@Service
public class InventoryDashboardServiceImpl implements InventoryDashboardService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final LowStockService lowStockService;

    public InventoryDashboardServiceImpl(ProductRepository productRepository,
                                         BatchRepository batchRepository,
                                         LowStockService lowStockService) {
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.lowStockService = lowStockService;
    }

    @Override
    @Transactional(readOnly = true)
    public InventoryDashboardDto getDashboardStats(int nearExpiryDays) {
        long totalProducts = productRepository.count();
        int lowStockCount;
        try {
            lowStockCount = lowStockService.getLowStockProducts(null, null, null).size();
        } catch (Exception e) {
            lowStockCount = 0;
        }
        LocalDate today = LocalDate.now();
        LocalDate expiryUntil = today.plusDays(nearExpiryDays);
        long nearExpiryCount = batchRepository.countByExpiryDateBetween(today, expiryUntil);
        long totalInventoryValue = 0L; // TODO: Calculate from StockLevel and PharmacyInventory
        return new InventoryDashboardDto(totalProducts, lowStockCount, nearExpiryCount, totalInventoryValue);
    }
}
