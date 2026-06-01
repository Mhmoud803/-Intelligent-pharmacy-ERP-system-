package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.PurchaseOrderItem;
import com.erp.purchases.enums.PurchaseOrderStatus;
import com.erp.purchases.repository.PurchaseOrderItemRepository;
import com.erp.shared.entity.Supplier;
import com.erp.shared.entity.User;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.exception.InvalidPurchaseOrderStateException;
import com.erp.warehouse.exception.InvalidReceiptStateException;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.WarehouseRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.LocalDateTime;
import java.util.List;

@Service("warehouseGoodsReceiptService")
@Transactional
public class GoodsReceiptService {

    private final GoodsReceiptRepository goodsReceiptRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final PurchaseOrderItemRepository poItemRepository;
    private final WarehouseInventoryService inventoryService;
    private final EntityManager entityManager;

    public GoodsReceiptService(GoodsReceiptRepository goodsReceiptRepository,
                               WarehouseRepository warehouseRepository,
                               ProductRepository productRepository,
                               PurchaseOrderItemRepository poItemRepository,
                               WarehouseInventoryService inventoryService,
                               EntityManager entityManager) {
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.poItemRepository = poItemRepository;
        this.inventoryService = inventoryService;
        this.entityManager = entityManager;
    }

    /**
     * Create a goods receipt from a purchase order.
     * Receipt lines are auto-populated from the PO items.
     * Status is set to PENDING — inventory is NOT updated yet.
     */
    public GoodsReceipt createReceipt(Long poId, Long warehouseId, Long createdById) {

        PurchaseOrder po = entityManager.find(PurchaseOrder.class, poId);
        if (po == null) {
            throw new NotFoundException("Purchase order not found: " + poId);
        }

        if (po.getStatus() != PurchaseOrderStatus.APPROVED
                && po.getStatus() != PurchaseOrderStatus.COMPLETED) {
            throw new InvalidPurchaseOrderStateException(
                    "Cannot receive against PO " + poId + " — current status is "
                            + po.getStatus() + ". Only APPROVED or COMPLETED POs can be received.");
        }

        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new WarehouseNotFoundException(
                        "Warehouse not found: " + warehouseId));

        GoodsReceipt receipt = new GoodsReceipt();
        receipt.setPurchaseOrder(po);
        receipt.setWarehouse(warehouse);
        receipt.setStatus(GoodsReceiptStatus.PENDING);
        receipt.setReceivedAt(LocalDateTime.now());
        receipt.setCreatedAt(LocalDateTime.now());

        if (po.getSupplierId() != null) {
            Supplier supplier = entityManager.find(Supplier.class, po.getSupplierId().longValue());
            receipt.setSupplier(supplier);
        }

        if (createdById != null) {
            User user = entityManager.find(User.class, createdById);
            receipt.setCreatedBy(user);
        }

        List<PurchaseOrderItem> poItems = poItemRepository.findByPoId(poId);
        if (poItems.isEmpty()) {
            throw new NotFoundException("No items found for PO " + poId);
        }

        for (PurchaseOrderItem poItem : poItems) {
            Product product = productRepository.findById(poItem.getProductId())
                    .orElseThrow(() -> new NotFoundException(
                            "Product not found: " + poItem.getProductId()));

            GoodsReceiptLine line = new GoodsReceiptLine();
            line.setGoodsReceipt(receipt);
            line.setProduct(product);
            line.setOrderedQuantity(poItem.getQuantity());
            line.setQtyReceived(poItem.getQuantity());
            receipt.getLines().add(line);
        }

        return goodsReceiptRepository.save(receipt);
    }

    /**
     * Confirm receipt — transitions PENDING → BLOCKED.
     * For each line, calls inventoryService.blockStock to quarantine the goods
     * pending quality inspection.
     */
    public GoodsReceipt confirmReceipt(Long receiptId) {
        GoodsReceipt receipt = findReceipt(receiptId);
        if (receipt.getStatus() != GoodsReceiptStatus.PENDING) {
            throw new InvalidReceiptStateException(
                    "Receipt " + receiptId + " is " + receipt.getStatus()
                            + "; only PENDING receipts can be confirmed");
        }

        Long warehouseId = receipt.getWarehouse().getId();
        for (GoodsReceiptLine line : receipt.getLines()) {
            inventoryService.blockStock(
                    line.getProduct().getId(),
                    line.getQtyReceived(),
                    warehouseId);
        }

        receipt.setStatus(GoodsReceiptStatus.BLOCKED);
        return goodsReceiptRepository.save(receipt);
    }

    @Transactional(readOnly = true)
    public GoodsReceipt getById(Long id) {
        return findReceipt(id);
    }

    @Transactional(readOnly = true)
    public List<GoodsReceipt> getByStatus(GoodsReceiptStatus status) {
        return goodsReceiptRepository.findByStatus(status);
    }

    @Transactional(readOnly = true)
    public List<GoodsReceipt> getByWarehouse(Long warehouseId) {
        return goodsReceiptRepository.findByWarehouseId(warehouseId);
    }

    @Transactional(readOnly = true)
    public List<GoodsReceipt> getAll() {
        return goodsReceiptRepository.findAll();
    }

    private GoodsReceipt findReceipt(Long id) {
        return goodsReceiptRepository.findById(id)
                .orElseThrow(() -> new NotFoundException("Goods receipt not found: " + id));
    }
}
