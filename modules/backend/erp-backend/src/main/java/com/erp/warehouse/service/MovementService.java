package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.Movement;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.MovementRepository;
import com.erp.warehouse.repo.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class MovementService {

    private final MovementRepository movementRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;

    public MovementService(MovementRepository movementRepository,
                           WarehouseRepository warehouseRepository,
                           ProductRepository productRepository) {
        this.movementRepository = movementRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
    }

    /**
     * Record a product movement between two warehouses.
     * Either source or destination may be {@code null} (inbound / outbound).
     */
    public Movement recordMovement(Long sourceWarehouseId,
                                   Long destinationWarehouseId,
                                   UUID productId,
                                   Integer quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));

        Movement movement = new Movement();
        movement.setProduct(product);
        movement.setQuantityMoved(quantity);
        movement.setMovementDate(LocalDateTime.now());

        if (sourceWarehouseId != null) {
            Warehouse source = warehouseRepository.findById(sourceWarehouseId)
                    .orElseThrow(() -> new WarehouseNotFoundException(
                            "Source warehouse not found: " + sourceWarehouseId));
            movement.setSourceWarehouse(source);
        }

        if (destinationWarehouseId != null) {
            Warehouse dest = warehouseRepository.findById(destinationWarehouseId)
                    .orElseThrow(() -> new WarehouseNotFoundException(
                            "Destination warehouse not found: " + destinationWarehouseId));
            movement.setDestinationWarehouse(dest);
        }

        return movementRepository.save(movement);
    }

    @Transactional(readOnly = true)
    public List<Movement> getMovementsByProduct(UUID productId) {
        return movementRepository.findByProductId(productId);
    }

    @Transactional(readOnly = true)
    public List<Movement> getMovementsByWarehouse(Long warehouseId) {
        List<Movement> outbound = movementRepository.findBySourceWarehouseId(warehouseId);
        List<Movement> inbound = movementRepository.findByDestinationWarehouseId(warehouseId);
        outbound.addAll(inbound);
        return outbound;
    }
}
