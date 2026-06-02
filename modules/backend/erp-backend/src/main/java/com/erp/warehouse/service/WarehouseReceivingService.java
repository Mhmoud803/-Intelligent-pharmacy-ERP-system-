package com.erp.warehouse.service;

import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.WarehousePurchaseOrder;
import com.erp.warehouse.dto.WarehousePurchaseOrderDTO;
import com.erp.inventory.entity.Batch;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.LocationRepository;
import com.erp.warehouse.repo.WarehousePurchaseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.time.LocalDate;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class WarehouseReceivingService {

    private final WarehousePurchaseOrderRepository purchaseOrderRepository;
    private final WarehouseInventoryService inventoryService;
    private final ProductRepository productRepository;
    private final BatchRepository batchRepository;
    private final LocationRepository locationRepository;

    public WarehouseReceivingService(WarehousePurchaseOrderRepository purchaseOrderRepository,
                                     WarehouseInventoryService inventoryService,
                                     ProductRepository productRepository,
                                     BatchRepository batchRepository,
                                     LocationRepository locationRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.inventoryService = inventoryService;
        this.productRepository = productRepository;
        this.batchRepository = batchRepository;
        this.locationRepository = locationRepository;
    }

    @Transactional(readOnly = true)
    public List<WarehousePurchaseOrderDTO> getIncomingPurchaseOrders() {
        return purchaseOrderRepository.findAll().stream()
                .filter(po -> "OPEN".equals(po.getStatus()) || "DELIVERED".equals(po.getStatus()))
                .map(po -> {
                    String productName = productRepository.findById(po.getProductId())
                            .map(com.erp.inventory.entity.Product::getName)
                            .orElse("Unknown");
                    return new WarehousePurchaseOrderDTO(
                            po.getId(),
                            po.getWarehouseId(),
                            po.getProductId(),
                            productName,
                            po.getRequestedQty(),
                            po.getStatus(),
                            po.getRequestedDate(),
                            po.getCreatedAt(),
                            po.getRejectionReason(),
                            po.getReceivedDate()
                    );
                }).toList();
    }

    @Transactional
    public void acceptPurchaseOrder(Long poId) {
        WarehousePurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new RuntimeException("Purchase Order not found"));

        if (!"OPEN".equals(po.getStatus()) && !"DELIVERED".equals(po.getStatus())) {
            throw new IllegalStateException("Purchase Order cannot be received in its current state: " + po.getStatus());
        }

        po.setStatus("RECEIVED_ACCEPTED");
        po.setReceivedDate(LocalDateTime.now());
        
        // Increase the physical stock in the warehouse
        inventoryService.increaseAvailableStock(po.getProductId(), po.getRequestedQty(), po.getWarehouseId());

        // Auto-create Batch for the received items so they appear in FEFO dispatch logic
        UUID locationId = inventoryService.resolveLocationId(po.getWarehouseId());
        Batch newBatch = new Batch();
        newBatch.setProduct(productRepository.getReferenceById(po.getProductId()));
        newBatch.setLocation(locationRepository.getReferenceById(locationId));
        newBatch.setBatchNumber("WPO-" + po.getId() + "-" + System.currentTimeMillis());
        newBatch.setReceivingDate(LocalDate.now());
        newBatch.setExpiryDate(LocalDate.now().plusYears(1));
        newBatch.setQuantity(po.getRequestedQty());
        newBatch.setCost(0);
        batchRepository.save(newBatch);

        purchaseOrderRepository.saveAndFlush(po);
    }

    @Transactional
    public void rejectPurchaseOrder(Long poId, String reason) {
        WarehousePurchaseOrder po = purchaseOrderRepository.findById(poId)
                .orElseThrow(() -> new RuntimeException("Purchase Order not found"));

        if (!"OPEN".equals(po.getStatus()) && !"DELIVERED".equals(po.getStatus())) {
            throw new IllegalStateException("Purchase Order cannot be rejected in its current state: " + po.getStatus());
        }

        po.setStatus("RECEIVED_REJECTED");
        po.setRejectionReason(reason);
        po.setReceivedDate(LocalDateTime.now());

        // Do NOT increment stock for rejected orders

        purchaseOrderRepository.saveAndFlush(po);
    }
}
