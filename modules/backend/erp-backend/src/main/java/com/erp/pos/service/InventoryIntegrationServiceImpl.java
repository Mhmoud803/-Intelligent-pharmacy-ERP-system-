package com.erp.pos.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.PharmacyInventory;
import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.PharmacyInventoryRepository;
import com.erp.inventory.repository.ProductRepository;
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
    private final PharmacyInventoryRepository pharmacyInventoryRepository;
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
        // Fetch available inventory batches from pharmacy_inventory table ordered by expiry FEFO
        List<PharmacyInventory> inventories = pharmacyInventoryRepository.findAvailableByProductAndLocationOrderByExpiryAsc(
                product.getId(), locationId);

        int totalAvailableQty = inventories.stream()
                .mapToInt(PharmacyInventory::getQuantity)
                .sum();

        if (totalAvailableQty < quantityNeeded) {
            throw new InsufficientStockException(
                    "Insufficient stock for product " + product.getName() + " (id=" + product.getId() + ")");
        }

        int remaining = quantityNeeded;
        UUID primaryBatchId = null;

        for (PharmacyInventory pi : inventories) {
            if (remaining <= 0) {
                break;
            }
            int onHand = pi.getQuantity();
            if (onHand <= 0) {
                continue;
            }
            if (primaryBatchId == null) {
                primaryBatchId = pi.getBatch().getId();
            }
            int take = Math.min(onHand, remaining);
            pi.setQuantity(onHand - take);
            pharmacyInventoryRepository.save(pi);
            remaining -= take;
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
            Batch savedBatch = batchRepository.save(batch);
            
            // Add to PharmacyInventory
            PharmacyInventory pi = new PharmacyInventory();
            pi.setLocation(loc);
            pi.setBatch(savedBatch);
            pi.setQuantity(item.getReceivedQuantity());
            pharmacyInventoryRepository.save(pi);
        }
    }
}
