package com.erp.warehouse.service;

import com.erp.inventory.event.ReplenishmentEvent;
import com.erp.warehouse.domain.InventoryWarehouseRequest;
import com.erp.warehouse.domain.Warehouse;
import com.erp.warehouse.domain.WarehousePurchaseOrder;
import com.erp.warehouse.repo.InventoryWarehouseRequestRepository;
import com.erp.warehouse.repo.WarehousePurchaseOrderRepository;
import com.erp.warehouse.repo.WarehouseRepository;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Propagation;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.transaction.event.TransactionPhase;
import org.springframework.transaction.event.TransactionalEventListener;

import java.time.LocalDate;
import java.util.Collections;
import java.util.Collections;
import java.util.Optional;
import java.util.UUID;

@Service
public class WarehouseFulfillmentService {

    private static final Logger logger = LoggerFactory.getLogger(WarehouseFulfillmentService.class);

    private final InventoryWarehouseRequestRepository requestRepository;
    private final WarehouseRepository warehouseRepository;
    private final WarehouseInventoryService inventoryService;
    private final TransferService transferService;
    private final WarehousePurchaseOrderRepository purchaseOrderRepository;
    private final com.erp.inventory.repository.ProductRepository productRepository;
    private final com.erp.inventory.repository.LocationRepository locationRepository;
    private final com.erp.warehouse.repo.StockTransferRepository stockTransferRepository;
    private final WholeBatchDispatchService wholeBatchDispatchService;

    public WarehouseFulfillmentService(InventoryWarehouseRequestRepository requestRepository,
                                       WarehouseRepository warehouseRepository,
                                       WarehouseInventoryService inventoryService,
                                       TransferService transferService,
                                       WarehousePurchaseOrderRepository purchaseOrderRepository,
                                       com.erp.inventory.repository.ProductRepository productRepository,
                                       com.erp.inventory.repository.LocationRepository locationRepository,
                                       com.erp.warehouse.repo.StockTransferRepository stockTransferRepository,
                                       WholeBatchDispatchService wholeBatchDispatchService) {
        this.requestRepository = requestRepository;
        this.warehouseRepository = warehouseRepository;
        this.inventoryService = inventoryService;
        this.transferService = transferService;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.stockTransferRepository = stockTransferRepository;
        this.wholeBatchDispatchService = wholeBatchDispatchService;
    }

    @Transactional(readOnly = true)
    public java.util.List<com.erp.warehouse.dto.WarehouseRequestResponseDTO> getRequestsWithDetails() {
        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue().orElse(null);
        Long mainWarehouseId = mainWarehouse != null ? mainWarehouse.getId() : 1L;

        return requestRepository.findAllByOrderByIdDesc().stream().map(req -> {
            String productName = req.getProductId() != null 
                ? productRepository.findById(req.getProductId()).map(com.erp.inventory.entity.Product::getName).orElse("Unknown") 
                : "Unknown";
            
            String locName = req.getLocationId() != null 
                ? locationRepository.findById(req.getLocationId()).map(com.erp.inventory.entity.Location::getLocationName).orElse("Unknown") 
                : "Unknown";
                
            Integer stock = inventoryService.getAvailableStock(req.getProductId(), mainWarehouseId);

            return new com.erp.warehouse.dto.WarehouseRequestResponseDTO(
                    req.getId(),
                    req.getProductId(),
                    productName,
                    req.getLocationId(),
                    locName,
                    req.getRequestedQty(),
                    stock,
                    req.getStatus(),
                    req.getSupplierId(),
                    req.getRequestedDate()
            );
        }).toList();
    }

    @TransactionalEventListener(phase = TransactionPhase.AFTER_COMMIT)
    @Transactional(propagation = Propagation.REQUIRES_NEW)
    public void handleReplenishmentEvent(ReplenishmentEvent event) {
        logger.info("=== START: Received ReplenishmentEvent for request ID: {} ===", event.getReplenishmentRequestId());

        Optional<InventoryWarehouseRequest> requestOpt = requestRepository.findById(event.getReplenishmentRequestId());
        if (requestOpt.isEmpty()) {
            logger.warn("InventoryWarehouseRequest with ID {} not found.", event.getReplenishmentRequestId());
            return;
        }

        InventoryWarehouseRequest request = requestOpt.get();
        
        // Manual Workflow: Just register it for the UI and stop here.
        logger.info("Registering request {} in the warehouse view for MANUAL action. Status set to PENDING.", request.getId());
        request.setStatus("PENDING");
        requestRepository.saveAndFlush(request);
    }

    // --- MANUAL UI ACTIONS ---

    @Transactional
    public void manualFulfill(Long requestId) {
        InventoryWarehouseRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found"));
                
        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue()
                .orElseThrow(() -> new RuntimeException("Main warehouse not found"));
                
        Warehouse destWarehouse = null;
        if (request.getLocationId() != null) {
            destWarehouse = warehouseRepository.findByLocationId(request.getLocationId()).orElse(null);
        }

        if (destWarehouse != null && !destWarehouse.getId().equals(mainWarehouse.getId())) {
            // Still internal warehouse transfer, use TransferService
            TransferService.TransferItemInput input = new TransferService.TransferItemInput(
                    request.getProductId(), request.getRequestedQty(), null);
            transferService.createTransfer(mainWarehouse.getId(), destWarehouse.getId(), Collections.singletonList(input));
        } else if (request.getLocationId() != null) {
            // Destination is a pharmacy / branch — whole-batch FEFO dispatch from main warehouse
            UUID sourceLocationId = inventoryService.resolveLocationId(mainWarehouse.getId());
            WholeBatchDispatchService.WholeBatchDispatchResult dispatchResult =
                    wholeBatchDispatchService.dispatchWholeBatchesFefo(
                            request.getProductId(),
                            sourceLocationId,
                            request.getLocationId(),
                            request.getRequestedQty());

            com.erp.warehouse.domain.StockTransfer stockTransfer = new com.erp.warehouse.domain.StockTransfer();
            stockTransfer.setSourceWarehouse(mainWarehouse);
            stockTransfer.setProductId(request.getProductId());
            stockTransfer.setDestinationInventoryId(request.getLocationId());
            stockTransfer.setQuantityTransferred(dispatchResult.dispatchedQuantity());
            stockTransfer.setStatus("IN_TRANSIT");
            stockTransfer.setTransferDate(java.time.LocalDate.now());

            stockTransferRepository.save(stockTransfer);
        }

        request.setStatus("FULFILLED");
        requestRepository.saveAndFlush(request);
        logger.info("Manually fulfilled request {}", requestId);
    }

    @Transactional
    public void manualPurchase(UUID productId, Integer requestedQty) {
        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue()
                .orElseThrow(() -> new RuntimeException("Main warehouse not found"));

        WarehousePurchaseOrder wpo = new WarehousePurchaseOrder();
        wpo.setWarehouseId(mainWarehouse.getId());
        wpo.setProductId(productId);
        wpo.setRequestedQty(requestedQty);
        wpo.setStatus("OPEN");
        wpo.setRequestedDate(LocalDate.now());

        purchaseOrderRepository.saveAndFlush(wpo);
        logger.info("Manually generated Purchase Order for product {}", productId);
        
        // Also update the original requests to PENDING_PURCHASE if desired,
        // though typically manualPurchase is done for a specific request. 
        // We'll leave it simple for now.
    }

    @Transactional(readOnly = true)
    public java.util.List<com.erp.warehouse.dto.StockTransferDTO> getDispatchedTransfers() {
        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue().orElse(null);
        if (mainWarehouse == null) return Collections.emptyList();
        return stockTransferRepository.findBySourceWarehouseIdOrderByIdDesc(mainWarehouse.getId()).stream().map(transfer -> {
            String productName = transfer.getProductId() != null 
                ? productRepository.findById(transfer.getProductId()).map(com.erp.inventory.entity.Product::getName).orElse("Unknown") 
                : "Unknown";

            return new com.erp.warehouse.dto.StockTransferDTO(
                    transfer.getId(),
                    transfer.getProductId(),
                    productName,
                    transfer.getSourceWarehouse().getId(),
                    transfer.getDestinationInventoryId(),
                    transfer.getQuantityTransferred(),
                    transfer.getStatus(),
                    transfer.getTransferDate()
            );
        }).toList();
    }
}
