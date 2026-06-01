package com.erp.warehouse.service;

import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.Product;
import com.erp.inventory.entity.StockLevel;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.LocationRepository;
import com.erp.inventory.repository.ProductRepository;
import com.erp.inventory.repository.StockLevelRepository;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.exception.InsufficientStockException;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.UUID;

/**
 * Bridge between the Warehouse module and the Inventory module.
 * All stock mutations from warehouse workflows go through this service
 * so that inventory logic remains centralised.
 *
 * Each Warehouse must have an associated {@code locationId} that maps
 * to a row in the {@code location} table, since inventory stock levels
 * are tracked per (product, location).
 */
@Service
@Transactional
public class WarehouseInventoryService {

    private static final String STOCK_TYPE_BLOCKED = "BLOCKED";
    private static final String STOCK_TYPE_AVAILABLE = "AVAILABLE";

    private final StockLevelRepository stockLevelRepository;
    private final ProductRepository productRepository;
    private final LocationRepository locationRepository;
    private final WarehouseRepository warehouseRepository;

    public WarehouseInventoryService(StockLevelRepository stockLevelRepository,
                                     ProductRepository productRepository,
                                     LocationRepository locationRepository,
                                     WarehouseRepository warehouseRepository) {
        this.stockLevelRepository = stockLevelRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.warehouseRepository = warehouseRepository;
    }

    /**
     * Place received stock into BLOCKED status (pending inspection).
     */
    public void blockStock(UUID productId, Integer quantity, Long warehouseId) {
        UUID locationId = resolveLocationId(warehouseId);
        StockLevel level = getOrCreate(productId, locationId, STOCK_TYPE_BLOCKED);
        level.setOnHandQuantity(level.getOnHandQuantity() + quantity);
        stockLevelRepository.save(level);
    }

    /**
     * Inspection passed — move stock from BLOCKED to AVAILABLE.
     */
    public void releaseBlockedStock(UUID productId, Integer quantity, Long warehouseId) {
        UUID locationId = resolveLocationId(warehouseId);

        StockLevel blocked = findLevel(productId, locationId, STOCK_TYPE_BLOCKED);
        assertSufficientStock(blocked, quantity, "blocked");
        blocked.setOnHandQuantity(blocked.getOnHandQuantity() - quantity);
        stockLevelRepository.save(blocked);

        StockLevel available = getOrCreate(productId, locationId, STOCK_TYPE_AVAILABLE);
        available.setOnHandQuantity(available.getOnHandQuantity() + quantity);
        stockLevelRepository.save(available);
    }

    /**
     * Inspection failed — remove BLOCKED stock (returned to supplier).
     */
    public void removeBlockedStock(UUID productId, Integer quantity, Long warehouseId) {
        UUID locationId = resolveLocationId(warehouseId);
        StockLevel blocked = findLevel(productId, locationId, STOCK_TYPE_BLOCKED);
        assertSufficientStock(blocked, quantity, "blocked");
        blocked.setOnHandQuantity(blocked.getOnHandQuantity() - quantity);
        stockLevelRepository.save(blocked);
    }

    /**
     * Decrease AVAILABLE stock (e.g. transfer dispatch from source warehouse).
     */
    public void decreaseAvailableStock(UUID productId, Integer quantity, Long warehouseId) {
        UUID locationId = resolveLocationId(warehouseId);
        decreaseAvailableStockByLocation(productId, quantity, locationId);
    }

    /**
     * Decrease AVAILABLE stock directly by location UUID (e.g. Purchase Returns).
     */
    public void decreaseAvailableStockByLocation(UUID productId, Integer quantity, UUID locationId) {
        StockLevel available = findLevel(productId, locationId, STOCK_TYPE_AVAILABLE);
        assertSufficientStock(available, quantity, "available");
        available.setOnHandQuantity(available.getOnHandQuantity() - quantity);
        stockLevelRepository.save(available);
    }

    /**
     * Increase AVAILABLE stock (e.g. transfer received at destination warehouse).
     */
    public void increaseAvailableStock(UUID productId, Integer quantity, Long warehouseId) {
        UUID locationId = resolveLocationId(warehouseId);
        increaseAvailableStockByLocation(productId, quantity, locationId);
    }

    /**
     * Increase AVAILABLE stock directly by location UUID (e.g. Warehouse Returns).
     */
    public void increaseAvailableStockByLocation(UUID productId, Integer quantity, UUID locationId) {
        StockLevel available = getOrCreate(productId, locationId, STOCK_TYPE_AVAILABLE);
        available.setOnHandQuantity(available.getOnHandQuantity() + quantity);
        stockLevelRepository.save(available);
    }

    /**
     * Read current AVAILABLE stock for a product at a warehouse.
     */
    @Transactional(readOnly = true)
    public int getAvailableStock(UUID productId, Long warehouseId) {
        UUID locationId = resolveLocationId(warehouseId);
        return stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, STOCK_TYPE_AVAILABLE)
                .map(StockLevel::getOnHandQuantity)
                .orElse(0);
    }

    // ── internal helpers ────────────────────────────────────────

    UUID resolveLocationId(Long warehouseId) {
        Warehouse wh = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new WarehouseNotFoundException(
                        "Warehouse not found: " + warehouseId));
        if (wh.getLocationId() == null) {
            throw new IllegalStateException(
                    "Warehouse " + warehouseId + " has no associated location. "
                            + "Set warehouse.location_id before performing stock operations.");
        }
        return wh.getLocationId();
    }

    private StockLevel findLevel(UUID productId, UUID locationId, String stockType) {
        return stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, stockType)
                .orElseThrow(() -> new NotFoundException(
                        "No " + stockType + " stock for product " + productId
                                + " at location " + locationId));
    }

    private StockLevel getOrCreate(UUID productId, UUID locationId, String stockType) {
        return stockLevelRepository.findByProductIdAndLocationIdAndStockType(productId, locationId, stockType)
                .orElseGet(() -> {
                    Product product = productRepository.findById(productId)
                            .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
                    Location location = locationRepository.findById(locationId)
                            .orElseThrow(() -> new NotFoundException("Location not found: " + locationId));

                    StockLevel sl = new StockLevel();
                    sl.setProduct(product);
                    sl.setLocation(location);
                    sl.setStockType(stockType);
                    sl.setOnHandQuantity(0);
                    return sl;
                });
    }

    private void assertSufficientStock(StockLevel level, Integer required, String label) {
        if (level.getOnHandQuantity() < required) {
            throw new InsufficientStockException(
                    "Insufficient " + label + " stock for product "
                            + level.getProduct().getId()
                            + " at location " + level.getLocation().getId()
                            + ": required " + required + ", on hand " + level.getOnHandQuantity());
        }
    }
}
