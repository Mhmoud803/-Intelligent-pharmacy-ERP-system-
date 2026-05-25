package com.erp.warehouse.service;

import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.WarehousePurchaseOrder;
import com.erp.warehouse.dto.WarehousePurchaseOrderDTO;
import com.erp.warehouse.repo.WarehousePurchaseOrderRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.List;

@Service
@Transactional
public class WarehouseReceivingService {

    private final WarehousePurchaseOrderRepository purchaseOrderRepository;
    private final WarehouseInventoryService inventoryService;
    private final ProductRepository productRepository;

    public WarehouseReceivingService(WarehousePurchaseOrderRepository purchaseOrderRepository,
                                     WarehouseInventoryService inventoryService,
                                     ProductRepository productRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.inventoryService = inventoryService;
        this.productRepository = productRepository;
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
                            po.getSupplierId(),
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
