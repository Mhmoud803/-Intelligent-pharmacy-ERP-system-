package com.erp.inventory.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.PharmacyInventory;
import com.erp.inventory.entity.WarehouseStock;
import com.erp.inventory.exception.InsufficientStockException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.PharmacyInventoryRepository;
import com.erp.inventory.repository.WarehouseStockRepository;
import com.erp.security.annotation.BypassTenantFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockTransferService {

    private final WarehouseStockRepository warehouseStockRepository;
    private final PharmacyInventoryRepository pharmacyInventoryRepository;
    private final LocationRepository locationRepository;
    private final BatchRepository batchRepository;

    /**
     * Transfers stock from a Warehouse location to a Pharmacy location.
     * Uses pessimistic locking to prevent race conditions.
     * Bypasses the tenant filter since it operates across two different locations.
     */
    @Transactional
    @BypassTenantFilter
    public void transferStock(UUID fromLocationId, UUID toLocationId, UUID batchId, int quantity) {
        
        if (quantity <= 0) {
            throw new IllegalArgumentException("Transfer quantity must be greater than zero.");
        }

        // 1. Deduct from Source (Warehouse)
        WarehouseStock sourceStock = warehouseStockRepository.findByLocationIdAndBatchId(fromLocationId, batchId)
                .orElseThrow(() -> new InsufficientStockException("Stock not found at source location for the given batch."));

        if (sourceStock.getQuantity() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock. Available: " + sourceStock.getQuantity() + ", Requested: " + quantity);
        }

        sourceStock.setQuantity(sourceStock.getQuantity() - quantity);
        warehouseStockRepository.save(sourceStock);

        // 2. Upsert to Target (Pharmacy)
        PharmacyInventory targetStock = pharmacyInventoryRepository.findByLocationIdAndBatchId(toLocationId, batchId)
                .orElseGet(() -> {
                    PharmacyInventory newStock = new PharmacyInventory();
                    // Using getReferenceById avoids a DB lookup, just creates a proxy reference
                    newStock.setLocation(locationRepository.getReferenceById(toLocationId));
                    newStock.setBatch(batchRepository.getReferenceById(batchId));
                    newStock.setQuantity(0);
                    return newStock;
                });

        targetStock.setQuantity(targetStock.getQuantity() + quantity);
        pharmacyInventoryRepository.save(targetStock);
    }
}
