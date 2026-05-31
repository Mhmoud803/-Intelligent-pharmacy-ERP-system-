package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.ReorderLevel;
import com.erp.warehouse.repo.ReorderLevelRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;
import java.util.UUID;

@Service
@Transactional(readOnly = true)
public class ReorderService {

    private final ReorderLevelRepository reorderLevelRepository;
    private final WarehouseInventoryService inventoryService;
    private final ProductRepository productRepository;

    public ReorderService(ReorderLevelRepository reorderLevelRepository,
                          WarehouseInventoryService inventoryService,
                          ProductRepository productRepository) {
        this.reorderLevelRepository = reorderLevelRepository;
        this.inventoryService = inventoryService;
        this.productRepository = productRepository;
    }

    /**
     * Check whether a product at a given warehouse is below its reorder threshold.
     *
     * @return true if current AVAILABLE stock < reorder threshold
     */
    public boolean checkReorderNeeded(UUID productId, Long warehouseId) {
        Optional<ReorderLevel> level = reorderLevelRepository.findByProductId(productId);
        if (level.isEmpty()) {
            return false;
        }
        int available = inventoryService.getAvailableStock(productId, warehouseId);
        return available < level.get().getReorderThreshold();
    }

    /**
     * Return the reorder threshold for a product, or -1 if none is configured.
     */
    public int getThreshold(UUID productId) {
        return reorderLevelRepository.findByProductId(productId)
                .map(ReorderLevel::getReorderThreshold)
                .orElse(-1);
    }

    @Transactional
    public ReorderLevel setThreshold(UUID productId, Integer threshold) {
        ReorderLevel level = reorderLevelRepository.findByProductId(productId)
                .orElseGet(() -> {
                    Product product = productRepository.findById(productId)
                            .orElseThrow(() -> new NotFoundException(
                                    "Product not found: " + productId));
                    ReorderLevel rl = new ReorderLevel();
                    rl.setProduct(product);
                    return rl;
                });
        level.setReorderThreshold(threshold);
        return reorderLevelRepository.save(level);
    }
}
