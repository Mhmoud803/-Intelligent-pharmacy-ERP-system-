package com.erp.warehouse.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.security.annotation.BypassTenantFilter;
import com.erp.warehouse.exception.InsufficientStockException;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

/**
 * Whole-batch FEFO dispatch: moves entire batches (no partial splits) until the
 * requested quantity is met or exceeded.
 * 
 * ARCHITECTURAL RULE (Strict Whole Batch Transfer):
 * Batches are NEVER split, cloned, or divided during warehouse or inventory transfers.
 * The batch `quantity` will ONLY be decreased by the upcoming Point of Sale (POS) 
 * module when items are directly sold/dispensed to the end consumer.
 */
@Service
@RequiredArgsConstructor
@Transactional
@BypassTenantFilter
public class WholeBatchDispatchService {

    private static final String STOCK_TYPE_AVAILABLE = "AVAILABLE";

    private final BatchRepository batchRepository;
    private final LocationRepository locationRepository;
    private final ProductRepository productRepository;
    private final StockLevelRepository stockLevelRepository;

    public record WholeBatchDispatchResult(int dispatchedQuantity, List<String> batchNumbers) {}

    /**
     * Select valid batches at source (FEFO), move each whole batch to destination until
     * {@code dispatchedQuantity >= requestedQuantity}, then sync aggregate stock levels.
     */
    public WholeBatchDispatchResult dispatchWholeBatchesFefo(
            UUID productId,
            UUID sourceLocationId,
            UUID destLocationId,
            int requestedQuantity) {

        if (requestedQuantity <= 0) {
            throw new IllegalArgumentException("Requested quantity must be positive");
        }

        List<Batch> candidates = batchRepository
                .findByProductIdAndLocationIdAndQuantityGreaterThanOrderByExpiryDateAsc(
                        productId, sourceLocationId, 0);

        int accumulated = 0;
        List<String> batchNumbers = new ArrayList<>();
        LocalDate today = LocalDate.now();

        for (Batch batch : candidates) {
            if (batch.getQuantity() == null || batch.getQuantity() <= 0) {
                continue;
            }
            if (batch.getExpiryDate() != null && batch.getExpiryDate().isBefore(today)) {
                continue;
            }

            int moved = moveEntireBatch(batch, destLocationId);
            if (moved <= 0) {
                continue;
            }

            accumulated += moved;
            if (batch.getBatchNumber() != null) {
                batchNumbers.add(batch.getBatchNumber());
            }

            if (accumulated >= requestedQuantity) {
                break;
            }
        }

        if (accumulated == 0) {
            throw new InsufficientStockException(
                    "عفواً، لا يوجد رصيد كافي أو تشغيلات صالحة من هذا الصنف في المستودع لصرفه.");
        }

        syncAvailableStockFromBatches(productId, sourceLocationId);
        syncAvailableStockFromBatches(productId, destLocationId);

        return new WholeBatchDispatchResult(accumulated, batchNumbers);
    }

    /**
     * Moves the full batch quantity to the destination location (whole-batch rule).
     */
    int moveEntireBatch(Batch batch, UUID destLocationId) {
        int qty = batch.getQuantity();
        if (qty <= 0) {
            return 0;
        }
        if (batch.getLocation() == null) {
            throw new IllegalStateException("Batch " + batch.getId() + " has no location");
        }
        if (batch.getLocation().getId().equals(destLocationId)) {
            return 0;
        }

        batch.setLocation(locationRepository.getReferenceById(destLocationId));
        batchRepository.save(batch);
        return qty;
    }

    public void syncAvailableStockFromBatches(UUID productId, UUID locationId) {
        int totalValid = batchRepository.calculateTotalValidQuantity(locationId, productId);
        StockLevel level = stockLevelRepository
                .findByProductIdAndLocationIdAndStockType(productId, locationId, STOCK_TYPE_AVAILABLE)
                .orElseGet(() -> {
                    Product product = productRepository.findById(productId)
                            .orElseThrow(() -> new IllegalArgumentException("Product not found: " + productId));
                    Location location = locationRepository.findById(locationId)
                            .orElseThrow(() -> new IllegalArgumentException("Location not found: " + locationId));
                    StockLevel sl = new StockLevel();
                    sl.setProduct(product);
                    sl.setLocation(location);
                    sl.setStockType(STOCK_TYPE_AVAILABLE);
                    sl.setOnHandQuantity(0);
                    return sl;
                });
        level.setOnHandQuantity(totalValid);
        stockLevelRepository.save(level);
    }
}
