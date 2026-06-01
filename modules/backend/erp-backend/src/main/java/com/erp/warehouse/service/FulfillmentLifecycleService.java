package com.erp.warehouse.service;

import com.erp.inventory.entity.Batch;
import com.erp.inventory.entity.Location;
import com.erp.inventory.entity.WarehouseStock;
import com.erp.inventory.entity.StockRequest;
import com.erp.inventory.enums.RequestEvent;
import com.erp.inventory.enums.RequestState;
import com.erp.inventory.repository.*;
import com.erp.inventory.service.StockRequestService;
import com.erp.purchases.entity.PurchaseOrder;
import com.erp.purchases.entity.PurchaseReturn;
import com.erp.purchases.entity.PurchaseReturnItem;
import com.erp.purchases.repository.PurchaseOrderRepository;
import com.erp.purchases.repository.PurchaseReturnRepository;
import com.erp.warehouse.domain.InternalReturn;
import com.erp.warehouse.domain.StockTransfer;
import com.erp.warehouse.repo.InternalReturnRepository;
import com.erp.warehouse.repo.StockTransferRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import jakarta.persistence.EntityManager;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
@Transactional
public class FulfillmentLifecycleService {

    private final StockTransferRepository stockTransferRepository;
    private final InternalReturnRepository internalReturnRepository;
    private final PurchaseReturnRepository purchaseReturnRepository;
    private final StockRequestRepository stockRequestRepository;
    private final StockRequestService stockRequestService;
    private final WarehouseStockRepository warehouseStockRepository;
    private final BatchRepository batchRepository;
    private final PurchaseOrderRepository purchaseOrderRepository;
    private final LocationRepository locationRepository;
    private final EntityManager entityManager;

    public void acceptTransfer(Long transferId) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new IllegalArgumentException("Stock Transfer not found: " + transferId));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new IllegalStateException("Transfer is not IN_TRANSIT: " + transfer.getStatus());
        }

        transfer.setStatus("COMPLETED");
        stockTransferRepository.save(transfer);

        // Find or create batch
        List<Batch> productBatches = batchRepository.findByProductId(transfer.getProductId());
        Batch batch;
        if (productBatches.isEmpty()) {
            batch = new Batch();
            batch.setProduct(entityManager.getReference(com.erp.inventory.entity.Product.class, transfer.getProductId()));
            batch.setBatchNumber("B-" + UUID.randomUUID().toString().substring(0, 8));
            batch.setExpiryDate(LocalDate.now().plusYears(1));
            batch = batchRepository.save(batch);
        } else {
            batch = productBatches.get(0);
        }

        final UUID destLocId = transfer.getDestinationInventoryId();
        
        // Add to location directly on the batch
        if (batch.getLocation() == null) {
            batch.setLocation(locationRepository.getReferenceById(destLocId));
            batch.setQuantity((batch.getQuantity() != null ? batch.getQuantity() : 0) + transfer.getQuantityTransferred());
            batchRepository.save(batch);
        } else if (!batch.getLocation().getId().equals(destLocId)) {
            // Create a child batch for this new location
            final Batch finalSourceBatch = batch;
            Batch childBatch = batchRepository.findByParentBatchIdAndLocationId(batch.getId(), destLocId)
                .orElseGet(() -> {
                    Batch b = new Batch();
                    b.setProduct(finalSourceBatch.getProduct());
                    b.setBatchNumber(finalSourceBatch.getBatchNumber());
                    b.setExpiryDate(finalSourceBatch.getExpiryDate());
                    b.setParentBatch(finalSourceBatch);
                    b.setLocation(locationRepository.getReferenceById(destLocId));
                    b.setQuantity(0);
                    return b;
                });
            childBatch.setQuantity(childBatch.getQuantity() + transfer.getQuantityTransferred());
            batchRepository.save(childBatch);
        } else {
            batch.setQuantity(batch.getQuantity() + transfer.getQuantityTransferred());
            batchRepository.save(batch);
        }

        // Update StockRequest
        List<StockRequest> requests = stockRequestRepository.findByRfqId(null); // Just load all and filter
        List<StockRequest> allReqs = stockRequestRepository.findAll();
        for (StockRequest req : allReqs) {
            if (transferId.equals(req.getStockTransferId())) {
                stockRequestService.sendEvent(req.getId(), RequestEvent.RECEIVE);
            }
        }
    }

    public void rejectTransfer(Long transferId, boolean isDefective, String reason) {
        StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new IllegalArgumentException("Stock Transfer not found: " + transferId));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new IllegalStateException("Transfer is not IN_TRANSIT: " + transfer.getStatus());
        }

        transfer.setStatus("REJECTED");
        stockTransferRepository.save(transfer);

        // Create InternalReturn
        InternalReturn internalReturn = new InternalReturn();
        internalReturn.setStockTransferId(transferId);
        internalReturn.setProductId(transfer.getProductId());
        internalReturn.setQuantity(transfer.getQuantityTransferred());
        internalReturn.setIsDefective(isDefective);
        internalReturn.setReason(reason);
        internalReturnRepository.save(internalReturn);

        // Load linked StockRequest (if any) to fetch PO details
        StockRequest linkedRequest = null;
        List<StockRequest> allReqs = stockRequestRepository.findAll();
        for (StockRequest req : allReqs) {
            if (transferId.equals(req.getStockTransferId())) {
                linkedRequest = req;
                stockRequestService.sendEvent(req.getId(), RequestEvent.REJECT);
            }
        }

        if (isDefective) {
            // Defective branch return triggers PurchaseReturn to supplier
            PurchaseReturn purchaseReturn = new PurchaseReturn();
            if (linkedRequest != null) {
                purchaseReturn.setPoId(linkedRequest.getPoId());
                if (linkedRequest.getPoId() != null) {
                    purchaseOrderRepository.findById(linkedRequest.getPoId()).ifPresent(po -> {
                        if (po.getSupplierId() != null) {
                            purchaseReturn.setSupplierId(po.getSupplierId().longValue());
                        }
                    });
                }
            }
            purchaseReturn.setReason("Branch Rejection (Defective): " + reason);
            purchaseReturn.setStatus("COMPLETED");

            List<PurchaseReturnItem> items = new ArrayList<>();
            PurchaseReturnItem item = new PurchaseReturnItem();
            item.setProductId(transfer.getProductId());
            item.setLocationId(transfer.getSourceWarehouse().getLocationId());
            item.setQuantity(transfer.getQuantityTransferred());
            items.add(item);
            purchaseReturn.setItems(items);

            purchaseReturnRepository.save(purchaseReturn);
        } else {
            // Mistaken transfer returns to available stock at Main Warehouse
            List<Batch> productBatches = batchRepository.findByProductId(transfer.getProductId());
            if (!productBatches.isEmpty()) {
                Batch batch = productBatches.get(0);
                UUID whLocationId = transfer.getSourceWarehouse().getLocationId();
                if (whLocationId != null) {
                    final UUID finalBatchId = batch.getId();
                    WarehouseStock ws = warehouseStockRepository.findByLocationIdAndBatchId(whLocationId, finalBatchId)
                            .orElseGet(() -> {
                                WarehouseStock newWs = new WarehouseStock();
                                newWs.setLocation(entityManager.getReference(Location.class, whLocationId));
                                newWs.setBatch(entityManager.getReference(Batch.class, finalBatchId));
                                newWs.setQuantity(0);
                                return newWs;
                            });
                    ws.setQuantity(ws.getQuantity() + transfer.getQuantityTransferred());
                    warehouseStockRepository.save(ws);
                }
            }
        }
    }
}
