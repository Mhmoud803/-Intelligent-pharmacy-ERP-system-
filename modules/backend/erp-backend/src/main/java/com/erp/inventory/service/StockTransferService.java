package com.erp.inventory.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.exception.InsufficientStockException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.security.annotation.BypassTenantFilter;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

@Service
@RequiredArgsConstructor
public class StockTransferService {

    private final LocationRepository locationRepository;
    private final BatchRepository batchRepository;
    private final com.erp.inventory.repository.StockLevelRepository stockLevelRepository;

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

        // 1. Deduct from Source
        Batch sourceBatch = batchRepository.findById(batchId)
                .orElseThrow(() -> new InsufficientStockException("Stock not found for the given batch."));

        if (!sourceBatch.getLocation().getId().equals(fromLocationId)) {
             throw new IllegalArgumentException("Batch is not located at the source location.");
        }

        if (sourceBatch.getQuantity() < quantity) {
            throw new InsufficientStockException(
                    "Insufficient stock. Available: " + sourceBatch.getQuantity() + ", Requested: " + quantity);
        }

        sourceBatch.setQuantity(sourceBatch.getQuantity() - quantity);
        batchRepository.save(sourceBatch);

        // Deduct from Source StockLevel
        com.erp.inventory.entity.StockLevel sourceStockLevel = stockLevelRepository.findByProductIdAndLocationId(sourceBatch.getProduct().getId(), fromLocationId)
                .orElseThrow(() -> new InsufficientStockException("Source stock level not found."));
        if (sourceStockLevel.getOnHandQuantity() < quantity) {
            throw new InsufficientStockException("Insufficient stock in source stock level.");
        }
        sourceStockLevel.setOnHandQuantity(sourceStockLevel.getOnHandQuantity() - quantity);
        stockLevelRepository.save(sourceStockLevel);

        // 2. Upsert to Target (Find a child batch with same attributes at target location, or create one)
        Batch targetBatch = batchRepository.findByParentBatchIdAndLocationId(batchId, toLocationId)
                .orElseGet(() -> {
                    Batch newBatch = new Batch();
                    newBatch.setProduct(sourceBatch.getProduct());
                    newBatch.setLocation(locationRepository.getReferenceById(toLocationId));
                    newBatch.setBatchNumber(sourceBatch.getBatchNumber());
                    newBatch.setCost(sourceBatch.getCost());
                    newBatch.setSupplierId(sourceBatch.getSupplierId());
                    newBatch.setManufacturingDate(sourceBatch.getManufacturingDate());
                    newBatch.setExpiryDate(sourceBatch.getExpiryDate());
                    newBatch.setReceivingDate(sourceBatch.getReceivingDate());
                    newBatch.setParentBatch(sourceBatch);
                    newBatch.setQuantity(0);
                    return newBatch;
                });

        targetBatch.setQuantity(targetBatch.getQuantity() + quantity);
        batchRepository.save(targetBatch);

        // Add to Target StockLevel
        com.erp.inventory.entity.StockLevel targetStockLevel = stockLevelRepository.findByProductIdAndLocationId(sourceBatch.getProduct().getId(), toLocationId)
                .orElseGet(() -> {
                    com.erp.inventory.entity.StockLevel newStockLevel = new com.erp.inventory.entity.StockLevel();
                    newStockLevel.setProduct(sourceBatch.getProduct());
                    newStockLevel.setLocation(locationRepository.getReferenceById(toLocationId));
                    newStockLevel.setOnHandQuantity(0);
                    newStockLevel.setMinStockLevel(0);
                    newStockLevel.setStockType("AVAILABLE");
                    return newStockLevel;
                });
        targetStockLevel.setOnHandQuantity(targetStockLevel.getOnHandQuantity() + quantity);
        stockLevelRepository.save(targetStockLevel);
    }
}
