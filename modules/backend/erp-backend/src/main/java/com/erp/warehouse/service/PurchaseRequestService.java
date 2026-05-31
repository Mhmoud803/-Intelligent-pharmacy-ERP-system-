package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.purchases.repository.PurchaseOrderRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.UUID;

/**
 * Bridge between warehouse orchestration and the Purchases module.
 * Creates purchase orders when no stock is available in the network.
 */
@Service
@Transactional
public class PurchaseRequestService {

    private static final Logger log = LoggerFactory.getLogger(PurchaseRequestService.class);

    private final PurchaseOrderRepository purchaseOrderRepository;
    private final PurchaseOrderItemRepository purchaseOrderItemRepository;
    private final ProductRepository productRepository;

    public PurchaseRequestService(PurchaseOrderRepository purchaseOrderRepository,
                                  PurchaseOrderItemRepository purchaseOrderItemRepository,
                                  ProductRepository productRepository) {
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.purchaseOrderItemRepository = purchaseOrderItemRepository;
        this.productRepository = productRepository;
    }

    /**
     * Create a purchase order for a product that is out of stock across the entire network.
     * Uses "DRAFT" status (maps to PENDING in Java enum via PurchaseOrderStatusConverter).
     */
    public void createPurchaseRequest(UUID productId, Integer quantity) {
        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));

        int unitCost = product.getCost() != null ? product.getCost() : 0;
        int totalAmount = unitCost * quantity;
        String poNumber = "PO-AUTO-" + System.currentTimeMillis();

        log.info("Creating auto purchase order {} for product {} qty {}", poNumber, productId, quantity);

        purchaseOrderRepository.insertPO(
                poNumber,
                LocalDate.now(),
                LocalDate.now().plusDays(7),
                null,
                null,
                "DRAFT",
                totalAmount,
                null
        );

        Long poId = purchaseOrderRepository.getLastInsertedId();

        purchaseOrderItemRepository.insertItem(
                poId,
                productId,
                unitCost,
                quantity,
                BigDecimal.ZERO
        );

        log.info("Auto purchase order created: PO ID={}, PO#={}", poId, poNumber);
    }
}
