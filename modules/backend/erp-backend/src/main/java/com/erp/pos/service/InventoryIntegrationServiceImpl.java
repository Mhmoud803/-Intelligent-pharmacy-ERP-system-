package com.erp.pos.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.pos.dto.CartItemDTO;
import com.erp.warehouse.exception.InsufficientStockException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;

@Service
@RequiredArgsConstructor
@Transactional
public class InventoryIntegrationServiceImpl implements InventoryIntegrationService {

    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;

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
        List<Batch> batches = batchRepository.findAvailableByProductAndLocationOrderByExpiryAsc(
                product.getId(), locationId, LocalDate.now());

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

        if (remaining > 0) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getName() + " (id=" + product.getId() + ")");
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
