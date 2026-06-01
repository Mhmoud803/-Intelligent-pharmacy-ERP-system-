package com.erp.warehouse.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.WarehouseStock;
import com.erp.inventory.entity.StockRequest;
import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.BatchRepository;
import com.erp.inventory.repository.StockRequestRepository;
import com.erp.inventory.repository.WarehouseStockRepository;
import com.erp.inventory.service.StockRequestService;
import com.erp.purchases.entity.PurchaseReturn;
import com.erp.purchases.entity.PurchaseReturnItem;
import com.erp.purchases.repository.PurchaseReturnRepository;
import com.erp.shared.entity.User;
import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.domain.GoodsReceiptLine;
import com.erp.warehouse.domain.InspectionRecord;
import com.erp.warehouse.domain.StockTransfer;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import com.erp.warehouse.enums.InspectionStatus;
import com.erp.warehouse.exception.InvalidReceiptStateException;
import com.erp.warehouse.repo.GoodsReceiptRepository;
import com.erp.warehouse.repo.InspectionRecordRepository;
import com.erp.warehouse.repo.StockTransferRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class InspectionService {

    private final InspectionRecordRepository inspectionRepository;
    private final GoodsReceiptRepository goodsReceiptRepository;
    private final WarehouseInventoryService inventoryService;
    private final EntityManager entityManager;
    private final BatchRepository batchRepository;
    private final WarehouseStockRepository warehouseStockRepository;
    private final PurchaseReturnRepository purchaseReturnRepository;
    private final StockRequestRepository stockRequestRepository;
    private final StockRequestService stockRequestService;
    private final StockTransferRepository stockTransferRepository;

    public InspectionService(InspectionRecordRepository inspectionRepository,
                             GoodsReceiptRepository goodsReceiptRepository,
                             WarehouseInventoryService inventoryService,
                             EntityManager entityManager,
                             BatchRepository batchRepository,
                             WarehouseStockRepository warehouseStockRepository,
                             PurchaseReturnRepository purchaseReturnRepository,
                             StockRequestRepository stockRequestRepository,
                             StockRequestService stockRequestService,
                             StockTransferRepository stockTransferRepository) {
        this.inspectionRepository = inspectionRepository;
        this.goodsReceiptRepository = goodsReceiptRepository;
        this.inventoryService = inventoryService;
        this.entityManager = entityManager;
        this.batchRepository = batchRepository;
        this.warehouseStockRepository = warehouseStockRepository;
        this.purchaseReturnRepository = purchaseReturnRepository;
        this.stockRequestRepository = stockRequestRepository;
        this.stockRequestService = stockRequestService;
        this.stockTransferRepository = stockTransferRepository;
    }

    /**
     * Inspect a BLOCKED goods receipt. The entire receipt is either released or rejected
     * atomically — partial inspection is not supported at this stage.
     *
     * @param receiptId   the goods receipt to inspect
     * @param decision    PASSED or FAILED
     * @param inspectedById user performing the inspection (nullable)
     * @param notes       free-text inspection notes (nullable)
     * @return the created InspectionRecord
     */
    public InspectionRecord inspectReceipt(Long receiptId,
                                           InspectionStatus decision,
                                           Long inspectedById,
                                           String notes) {
        if (decision == InspectionStatus.PENDING) {
            throw new IllegalArgumentException("Inspection decision must be PASSED or FAILED");
        }

        GoodsReceipt receipt = goodsReceiptRepository.findById(receiptId)
                .orElseThrow(() -> new NotFoundException("Goods receipt not found: " + receiptId));

        if (receipt.getStatus() != GoodsReceiptStatus.BLOCKED) {
            throw new InvalidReceiptStateException(
                    "Receipt " + receiptId + " is " + receipt.getStatus()
                            + "; only BLOCKED receipts can be inspected");
        }

        Long warehouseId = receipt.getWarehouse().getId();

        InspectionRecord record = new InspectionRecord();
        record.setGoodsReceipt(receipt);
        record.setStatus(decision);
        record.setInspectedAt(LocalDateTime.now());
        record.setNotes(notes);

        if (inspectedById != null) {
            User inspector = entityManager.find(User.class, inspectedById);
            record.setInspectedBy(inspector);
        }

        if (decision == InspectionStatus.PASSED) {
            for (GoodsReceiptLine line : receipt.getLines()) {
                inventoryService.releaseBlockedStock(
                        line.getProduct().getId(),
                        line.getQtyReceived(),
                        warehouseId);

                // Create or retrieve Batch
                List<Batch> existingBatches = batchRepository.findByProductId(line.getProduct().getId());
                Batch batch = null;
                if (existingBatches != null) {
                    for (Batch b : existingBatches) {
                        if (line.getBatchNumber() != null && line.getBatchNumber().equalsIgnoreCase(b.getBatchNumber())) {
                            batch = b;
                            break;
                        }
                    }
                }
                if (batch == null) {
                    batch = new Batch();
                    batch.setId(UUID.randomUUID());
                    batch.setProduct(line.getProduct());
                    batch.setBatchNumber(line.getBatchNumber() != null ? line.getBatchNumber() : "B-" + UUID.randomUUID().toString().substring(0, 8));
                    batch.setExpiryDate(line.getExpiryDate() != null ? line.getExpiryDate() : LocalDate.now().plusYears(1));
                    Batch saved = batchRepository.save(batch);
                    if (saved != null) {
                        batch = saved;
                    }
                }

                // Add to WarehouseStock
                UUID warehouseLocationId = receipt.getWarehouse().getLocationId();
                if (warehouseLocationId != null) {
                    final UUID finalBatchId = batch.getId();
                    WarehouseStock ws = warehouseStockRepository.findByLocationIdAndBatchId(warehouseLocationId, finalBatchId)
                            .orElseGet(() -> {
                                WarehouseStock newStock = new WarehouseStock();
                                newStock.setLocation(entityManager.getReference(Location.class, warehouseLocationId));
                                newStock.setBatch(entityManager.getReference(Batch.class, finalBatchId));
                                newStock.setQuantity(0);
                                return newStock;
                            });
                    ws.setQuantity(ws.getQuantity() + line.getQtyReceived());
                    warehouseStockRepository.save(ws);
                }
            }
            receipt.setStatus(GoodsReceiptStatus.RELEASED);

            // Automated Branch Dispatch (Phase 3 Step 1)
            if (receipt.getPurchaseOrder() != null) {
                Long poId = receipt.getPurchaseOrder().getPoId();
                List<StockRequest> requests = stockRequestRepository.findByPoId(poId);
                if (requests != null) {
                    for (StockRequest req : requests) {
                        if (req.getRequesterLocation() != null && !req.getRequesterLocation().getId().equals(receipt.getWarehouse().getLocationId())) {
                            // Find the batch for this product
                            List<Batch> productBatches = batchRepository.findByProductId(req.getProduct().getId());
                            if (productBatches != null && !productBatches.isEmpty()) {
                                Batch batch = productBatches.get(0);
                                UUID whLocationId = receipt.getWarehouse().getLocationId();
    
                                // Verify we have enough WarehouseStock
                                WarehouseStock ws = warehouseStockRepository.findByLocationIdAndBatchId(whLocationId, batch.getId()).orElse(null);
                                if (ws != null && ws.getQuantity() >= req.getRequestedQuantity()) {
                                    // Deduct from WarehouseStock
                                    ws.setQuantity(ws.getQuantity() - req.getRequestedQuantity());
                                    warehouseStockRepository.save(ws);
    
                                    // Create StockTransfer
                                    StockTransfer transfer = new StockTransfer();
                                    transfer.setProductId(req.getProduct().getId());
                                    transfer.setSourceWarehouse(receipt.getWarehouse());
                                    transfer.setDestinationInventoryId(req.getRequesterLocation().getId());
                                    transfer.setQuantityTransferred(req.getRequestedQuantity());
                                    transfer.setTransferDate(LocalDate.now());
                                    transfer.setStatus("IN_TRANSIT");
                                    transfer = stockTransferRepository.save(transfer);
    
                                    // Update StockRequest
                                    req.setStockTransferId(transfer.getId());
                                    stockRequestRepository.save(req);
                                    stockRequestService.sendEvent(req.getId(), RequestEvent.SHIP);
                                }
                            }
                        }
                    }
                }
            }
        } else {
            for (GoodsReceiptLine line : receipt.getLines()) {
                inventoryService.removeBlockedStock(
                        line.getProduct().getId(),
                        line.getQtyReceived(),
                        warehouseId);
            }
            receipt.setStatus(GoodsReceiptStatus.REJECTED);

            // Create PurchaseReturn (Phase 2 Step 3)
            PurchaseReturn purchaseReturn = new PurchaseReturn();
            purchaseReturn.setPoId(receipt.getPurchaseOrder() != null ? receipt.getPurchaseOrder().getPoId() : null);
            purchaseReturn.setGrId(receipt.getId());
            purchaseReturn.setSupplierId(receipt.getSupplier() != null ? receipt.getSupplier().getSupplierId().longValue() : null);
            purchaseReturn.setReason(notes != null ? notes : "Inspection Failed");
            purchaseReturn.setStatus("COMPLETED");

            List<PurchaseReturnItem> returnItems = new ArrayList<>();
            for (GoodsReceiptLine line : receipt.getLines()) {
                PurchaseReturnItem item = new PurchaseReturnItem();
                item.setProductId(line.getProduct().getId());
                item.setLocationId(receipt.getWarehouse().getLocationId());
                item.setQuantity(line.getQtyReceived());
                returnItems.add(item);
            }
            purchaseReturn.setItems(returnItems);
            purchaseReturnRepository.save(purchaseReturn);
        }

        goodsReceiptRepository.save(receipt);
        receipt.getInspections().add(record);
        return inspectionRepository.save(record);
    }

    @Transactional(readOnly = true)
    public List<InspectionRecord> getByReceipt(Long receiptId) {
        return inspectionRepository.findByGoodsReceiptId(receiptId);
    }

    @Transactional(readOnly = true)
    public List<InspectionRecord> getByStatus(InspectionStatus status) {
        return inspectionRepository.findByStatus(status);
    }
}
