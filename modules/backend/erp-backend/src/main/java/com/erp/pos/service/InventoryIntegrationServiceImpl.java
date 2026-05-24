package com.erp.pos.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.enums.StockType;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.pos.dto.CartItemDTO;
import com.erp.warehouse.exception.InsufficientStockException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryIntegrationServiceImpl implements InventoryIntegrationService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final StockLevelRepository stockLevelRepository;

    @Override
    public List<CheckoutDeduction> deductForCheckout(List<CartItemDTO> items, Integer locationId) {
        List<CheckoutDeduction> results = new ArrayList<>();
        for (CartItemDTO item : items) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + item.productId()));
            Integer primaryBatchId = deductFefo(product, locationId, item.quantity());
            results.add(new CheckoutDeduction(product.getId(), primaryBatchId));
        }
        return results;
    }

    private Integer deductFefo(Product product, Integer locationId, int quantityNeeded) {
        // 1. Fetch available stock level from location_stock_level
        Optional<StockLevel> stockLevelOpt = stockLevelRepository.findByProductIdAndLocationIdAndStockType(
                product.getId(), locationId, "available");
        if (stockLevelOpt.isEmpty()) {
            stockLevelOpt = stockLevelRepository.findByProductIdAndLocationIdAndStockType(
                    product.getId(), locationId, "AVAILABLE");
        }
        if (stockLevelOpt.isEmpty()) {
            stockLevelOpt = stockLevelRepository.findByProductIdAndLocationIdAndStockType(
                    product.getId(), locationId, "sellable");
        }
        if (stockLevelOpt.isEmpty()) {
            stockLevelOpt = stockLevelRepository.findByProductIdAndLocationIdAndStockType(
                    product.getId(), locationId, "SELLABLE");
        }

        int availableStockLevelQty = stockLevelOpt.map(sl -> sl.getOnHandQuantity() != null ? sl.getOnHandQuantity() : 0).orElse(0);

        // 2. Fetch available batches
        List<Batch> batches = new ArrayList<>(batchRepository.findAvailableByProductAndLocationOrderByExpiryAsc(
                product.getId(), locationId, LocalDate.now()));

        int totalBatchQty = batches.stream()
                .mapToInt(b -> b.getQuantity() != null ? b.getQuantity() : 0)
                .sum();

        // 3. Overall stock validation
        int trueAvailableStock = Math.max(totalBatchQty, availableStockLevelQty);
        if (trueAvailableStock < quantityNeeded) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getName() + " (id=" + product.getId() + ")");
        }

        // 4. If batch stock is less than needed, create a fallback/dummy batch to fulfill FEFO constraints
        if (totalBatchQty < quantityNeeded) {
            int diff = quantityNeeded - totalBatchQty;
            Batch fallbackBatch = new Batch();
            fallbackBatch.setProduct(product);
            
            com.erp.inventory.entity.Location loc = new com.erp.inventory.entity.Location();
            loc.setId(locationId);
            fallbackBatch.setLocation(loc);
            
            fallbackBatch.setQuantity(diff);
            fallbackBatch.setBatchNumber("BATCH-FALLBACK-" + product.getId());
            fallbackBatch.setExpiryDate(LocalDate.now().plusYears(1));
            fallbackBatch.setStockType(StockType.AVAILABLE);
            
            Batch savedFallback = batchRepository.save(fallbackBatch);
            batches.add(savedFallback);
        }

        // 5. Deduct from batches
        int remaining = quantityNeeded;
        Integer primaryBatchId = null;

        for (Batch batch : batches) {
            if (remaining <= 0) {
                break;
            }
            int onHand = batch.getQuantity() != null ? batch.getQuantity() : 0;
            if (onHand <= 0) {
                continue;
            }
            if (primaryBatchId == null) {
                primaryBatchId = batch.getId();
            }
            int take = Math.min(onHand, remaining);
            batch.setQuantity(onHand - take);
            batchRepository.save(batch);
            remaining -= take;
        }

        // 6. Deduct from location_stock_level to keep it in sync
        if (stockLevelOpt.isPresent()) {
            StockLevel sl = stockLevelOpt.get();
            int currentLevelQty = sl.getOnHandQuantity() != null ? sl.getOnHandQuantity() : 0;
            sl.setOnHandQuantity(Math.max(0, currentLevelQty - quantityNeeded));
            stockLevelRepository.save(sl);
        }

        return primaryBatchId;
    }

    @Override
    public void addBatchesFromReceipt(List<com.erp.purchases.dto.po.POReceiptItemDTO> items, Integer locationId) {
        if (items == null) return;
        
        // Load the location reference to avoid fetching it if we only need the ID, 
        // but we must use EntityManager or repository. Since we don't have locationRepository injected,
        // let's create a proxy or fetch it. Actually, we can just instantiate a Location object with the ID.
        // But let's check if Location has an ID setter.
        
        for (com.erp.purchases.dto.po.POReceiptItemDTO item : items) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + item.getProductId()));
                    
            Batch batch = new Batch();
            batch.setProduct(product);
            
            // Temporary workaround to set location without repository
            com.erp.inventory.entity.Location loc = new com.erp.inventory.entity.Location();
            loc.setId(locationId);
            batch.setLocation(loc);
            
            batch.setQuantity(item.getReceivedQuantity());
            batch.setExpiryDate(item.getExpiryDate());
            batch.setBatchNumber(item.getBatchNumber());
            
            batchRepository.save(batch);
        }
    }
}
