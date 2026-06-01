package com.erp.pos.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.pos.dto.CartItemDTO;
import com.erp.warehouse.exception.InsufficientStockException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryIntegrationServiceImpl implements InventoryIntegrationService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final StockLevelRepository stockLevelRepository;
    private final LocationRepository locationRepository;

    @Override
    public List<CheckoutDeduction> deductForCheckout(List<CartItemDTO> items, UUID locationId) {
        List<CheckoutDeduction> results = new ArrayList<>();
        for (CartItemDTO item : items) {
            Product product = productRepository.findById(item.productId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + item.productId()));
            UUID primaryBatchId = deductFefo(product, locationId, item.quantity());
            results.add(new CheckoutDeduction(product.getId(), primaryBatchId));
        }
        return results;
    }

    private UUID deductFefo(Product product, UUID locationId, int quantityNeeded) {
        com.erp.inventory.entity.StockLevel stockLevel = stockLevelRepository.findByProductIdAndLocationId(product.getId(), locationId)
                .orElseThrow(() -> new InsufficientStockException(
                        "Insufficient stock for product " + product.getName() + " (id=" + product.getId() + ")"));

        if (stockLevel.getOnHandQuantity() < quantityNeeded) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getName() + " (id=" + product.getId() + ")");
        }

        stockLevel.setOnHandQuantity(stockLevel.getOnHandQuantity() - quantityNeeded);
        stockLevelRepository.save(stockLevel);

        List<Batch> batches = batchRepository.findByProductIdAndLocationIdAndQuantityGreaterThanOrderByExpiryDateAsc(product.getId(), locationId, 0);
        
        UUID primaryBatchId = batches.isEmpty() ? null : batches.get(0).getId();
        int remaining = quantityNeeded;
        
        for (Batch batch : batches) {
            if (remaining <= 0) break;
            
            int toDeduct = Math.min(batch.getQuantity(), remaining);
            batch.setQuantity(batch.getQuantity() - toDeduct);
            batchRepository.save(batch);
            
            remaining -= toDeduct;
        }
        
        if (remaining > 0) {
            throw new InsufficientStockException(
                    "Data inconsistency: physical batches do not have enough total quantity for product " + product.getName());
        }

        return primaryBatchId;
    }

    @Override
    public void addBatchesFromReceipt(List<com.erp.purchases.dto.po.POReceiptItemDTO> items, UUID locationId) {
        if (items == null) return;
        
        Location loc = locationRepository.findById(locationId)
                .orElseThrow(() -> new NotFoundException("Location not found: " + locationId));
        
        for (com.erp.purchases.dto.po.POReceiptItemDTO item : items) {
            Product product = productRepository.findById(item.getProductId())
                    .orElseThrow(() -> new NotFoundException("Product not found: " + item.getProductId()));
                    
            // For now, create a new Batch. In real scenario, might find existing batch by batchNumber
            Batch batch = new Batch();
            batch.setProduct(product);
            batch.setBatchNumber(item.getBatchNumber());
            batch.setExpiryDate(item.getExpiryDate());
            batch.setLocation(loc);
            batch.setQuantity(item.getReceivedQuantity());
            batchRepository.save(batch);
        }
    }
}
