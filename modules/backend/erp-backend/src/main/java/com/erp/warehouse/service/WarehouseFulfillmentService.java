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
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import org.springframework.jdbc.core.JdbcTemplate;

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
    private final JdbcTemplate jdbcTemplate;

    public WarehouseFulfillmentService(InventoryWarehouseRequestRepository requestRepository,
                                       WarehouseRepository warehouseRepository,
                                       WarehouseInventoryService inventoryService,
                                       TransferService transferService,
                                       WarehousePurchaseOrderRepository purchaseOrderRepository,
                                       com.erp.inventory.repository.ProductRepository productRepository,
                                       com.erp.inventory.repository.LocationRepository locationRepository,
                                       com.erp.warehouse.repo.StockTransferRepository stockTransferRepository,
                                       WholeBatchDispatchService wholeBatchDispatchService,
                                       JdbcTemplate jdbcTemplate) {
        this.requestRepository = requestRepository;
        this.warehouseRepository = warehouseRepository;
        this.inventoryService = inventoryService;
        this.transferService = transferService;
        this.purchaseOrderRepository = purchaseOrderRepository;
        this.productRepository = productRepository;
        this.locationRepository = locationRepository;
        this.stockTransferRepository = stockTransferRepository;
        this.wholeBatchDispatchService = wholeBatchDispatchService;
        this.jdbcTemplate = jdbcTemplate;
    }

    @Transactional(readOnly = true)
    public java.util.List<com.erp.warehouse.dto.WarehouseRequestResponseDTO> getRequestsWithDetails(UUID locationId) {
        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue().orElse(null);
        Long warehouseId = locationId != null ? 
            warehouseRepository.findByLocationId(locationId).map(Warehouse::getId).orElse(mainWarehouse != null ? mainWarehouse.getId() : 1L) : 
            (mainWarehouse != null ? mainWarehouse.getId() : 1L);

        List<InventoryWarehouseRequest> requests;
        UUID targetLocation = locationId != null ? locationId : (mainWarehouse != null ? mainWarehouse.getLocationId() : null);

        if (targetLocation != null) {
            requests = requestRepository.findByTargetLocationIdOrderByIdDesc(targetLocation);
        } else {
            requests = requestRepository.findAllByOrderByIdDesc();
        }

        return requests.stream().map(req -> {
            String productName = req.getProductId() != null 
                ? productRepository.findById(req.getProductId()).map(com.erp.inventory.entity.Product::getName).orElse("Unknown") 
                : "Unknown";
            
            String locName = req.getLocationId() != null 
                ? locationRepository.findById(req.getLocationId()).map(com.erp.inventory.entity.Location::getLocationName).orElse("Unknown") 
                : "Unknown";
                
            Integer stock = inventoryService.getAvailableStock(req.getProductId(), warehouseId);

            return new com.erp.warehouse.dto.WarehouseRequestResponseDTO(
                    req.getId(),
                    req.getProductId(),
                    productName,
                    req.getLocationId(),
                    locName, // nodeName
                    locName, // locationName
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

        // The source warehouse is the one assigned to fulfill this request (targetLocationId of the request)
        UUID reqTarget = request.getTargetLocationId();
        Warehouse sourceWarehouse;
        UUID fulfillmentSourceLocationId;
        if (reqTarget != null) {
            sourceWarehouse = warehouseRepository.findByLocationId(reqTarget)
                    .orElseThrow(() -> new RuntimeException("Fulfillment source warehouse not found for location: " + reqTarget));
            fulfillmentSourceLocationId = reqTarget;
        } else {
            sourceWarehouse = warehouseRepository.findByIsMainWarehouseTrue()
                    .orElseThrow(() -> new RuntimeException("Main warehouse not found"));
            fulfillmentSourceLocationId = inventoryService.resolveLocationId(sourceWarehouse.getId());
        }

        // ARCHITECTURAL ENFORCEMENT: resolve the true dispatch destination — must always be a
        // warehouse or a direct-reporting location, never a downstream branch of another warehouse.
        UUID requesterLocationId = request.getLocationId();
        if (requesterLocationId != null) {
            // Check if the location is a BRANCH; if so, walk up to its parent warehouse
            java.util.Map<String, Object> locData = null;
            try {
                locData = jdbcTemplate.queryForMap(
                        "SELECT CAST(location_type AS text) AS l_type, parent_location_id FROM location WHERE location_id = ?",
                        requesterLocationId);
            } catch (Exception ignored) {}
            if (locData != null) {
                String typeStr = (String) locData.get("l_type");
                UUID parentId = (UUID) locData.get("parent_location_id");
                
                // If the branch belongs to a regional warehouse AND the regional warehouse is NOT the one fulfilling it
                // (which would mean a branch requested stock from its own regional warehouse), 
                // wait... no. If a branch requests from its Regional, the requester is the branch, and the parent is the Regional.
                // We should NOT route it to the Regional if the Regional is the one fulfilling! Because then destination = source.
                if (("BRANCH".equalsIgnoreCase(typeStr) || "PHARMACY".equalsIgnoreCase(typeStr))
                        && parentId != null
                        && !parentId.equals(fulfillmentSourceLocationId)) {
                    // This happens if a branch request somehow bypasses its regional warehouse and goes to Main,
                    // or if we escalate to Main. We route dispatch to that intermediate warehouse.
                    logger.warn("manualFulfill: requester {} is a branch under regional warehouse {}. " +
                            "Routing dispatch to regional warehouse.", requesterLocationId, parentId);
                    requesterLocationId = parentId;
                }
            }
        }

        if (requesterLocationId == null) {
            throw new RuntimeException("Cannot fulfill request " + requestId + ": no requester location set");
        }

        // Use FEFO dispatch for all destinations (branch directly under Main, or Regional Warehouse).
        // This ensures stock_transfer is always written — which is what both Dispatches page
        // (getDispatchedTransfers) and the Regional Warehouse receiving page read from.
        WholeBatchDispatchService.WholeBatchDispatchResult dispatchResult =
                wholeBatchDispatchService.dispatchWholeBatchesFefo(
                        request.getProductId(),
                        fulfillmentSourceLocationId,
                        requesterLocationId,
                        request.getRequestedQty());

        com.erp.warehouse.domain.StockTransfer stockTransfer = new com.erp.warehouse.domain.StockTransfer();
        stockTransfer.setSourceWarehouse(sourceWarehouse);
        stockTransfer.setProductId(request.getProductId());
        stockTransfer.setDestinationInventoryId(requesterLocationId);
        stockTransfer.setQuantityTransferred(dispatchResult.dispatchedQuantity());
        stockTransfer.setStatus("IN_TRANSIT");
        stockTransfer.setTransferDate(java.time.LocalDate.now());
        stockTransferRepository.save(stockTransfer);

        request.setStatus("FULFILLED");
        requestRepository.saveAndFlush(request);
        logger.info("Manually fulfilled request {} — dispatched {} units to {}",
                requestId, dispatchResult.dispatchedQuantity(), requesterLocationId);
    }

    @Transactional
    public void forwardToMainWarehouse(Long requestId) {
        InventoryWarehouseRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found"));

        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue()
                .orElseThrow(() -> new RuntimeException("Main warehouse not found"));

        // Mark the original branch→regional request as escalated
        request.setStatus("PENDING_PURCHASE");
        requestRepository.saveAndFlush(request);
        logger.info("Forwarded request {} to Main Warehouse", requestId);

        // ARCHITECTURAL ENFORCEMENT: The new escalated request's requester (req_loc_id) MUST be
        // the Regional Warehouse itself, never a downstream branch.
        // request.getTargetLocationId() is the Regional Warehouse (branch targeted it)
        UUID requesterLocationId = request.getTargetLocationId();

        // Defensive check: verify this location is a WAREHOUSE type, not a branch
        if (requesterLocationId != null) {
            try {
                java.util.Map<String, Object> locData = jdbcTemplate.queryForMap(
                        "SELECT CAST(location_type AS text) AS l_type, parent_location_id FROM location WHERE location_id = ?",
                        requesterLocationId);
                String typeStr = (String) locData.get("l_type");
                if ("BRANCH".equalsIgnoreCase(typeStr) || "PHARMACY".equalsIgnoreCase(typeStr)) {
                    // Walk up to the parent — this should never happen if routing is correct,
                    // but we defend against legacy/malformed data
                    UUID parentId = (UUID) locData.get("parent_location_id");
                    if (parentId != null) {
                        logger.error("ISOLATION VIOLATION: forwardToMainWarehouse called with branch {} as requester. " +
                                "Correcting to parent location {}.", requesterLocationId, parentId);
                        requesterLocationId = parentId;
                    }
                }
            } catch (Exception e) {
                logger.warn("Could not verify requester location type for {}: {}", requesterLocationId, e.getMessage());
            }
        } else {
            // Fallback: use the current warehouse's location from the request's own locationId parent
            requesterLocationId = request.getLocationId();
        }

        // Create the new escalated request: Regional Warehouse → Main Warehouse
        InventoryWarehouseRequest newRequest = new InventoryWarehouseRequest();
        newRequest.setProductId(request.getProductId());
        newRequest.setLocationId(requesterLocationId); // Strictly the Regional Warehouse
        newRequest.setRequestedQty(request.getRequestedQty());
        newRequest.setStatus("PENDING");
        newRequest.setRequestedDate(java.time.LocalDate.now());
        newRequest.setTargetLocationId(mainWarehouse.getLocationId());
        requestRepository.saveAndFlush(newRequest);
        logger.info("Created escalated request for Main Warehouse: requester={}, product={}, qty={}",
                requesterLocationId, request.getProductId(), request.getRequestedQty());
    }

    @Transactional
    public void escalateToPurchases(Long requestId) {
        InventoryWarehouseRequest request = requestRepository.findById(requestId)
                .orElseThrow(() -> new RuntimeException("Request not found"));
                
        Warehouse mainWarehouse = warehouseRepository.findByIsMainWarehouseTrue()
                .orElseThrow(() -> new RuntimeException("Main warehouse not found"));

        WarehousePurchaseOrder wpo = new WarehousePurchaseOrder();
        wpo.setWarehouseId(mainWarehouse.getId());
        wpo.setProductId(request.getProductId());
        wpo.setRequestedQty(request.getRequestedQty());
        wpo.setStatus("OPEN");
        wpo.setRequestedDate(java.time.LocalDate.now());

        purchaseOrderRepository.saveAndFlush(wpo);
        logger.info("Escalated request {} to Purchases as PO", requestId);

        request.setStatus("PENDING_PURCHASE");
        requestRepository.saveAndFlush(request);
    }

    @Transactional(readOnly = true)
    public java.util.List<com.erp.warehouse.dto.StockTransferDTO> getDispatchedTransfers(UUID locationId) {
        Warehouse warehouse = locationId != null ?
            warehouseRepository.findByLocationId(locationId).orElse(null) :
            warehouseRepository.findByIsMainWarehouseTrue().orElse(null);

        if (warehouse == null) return Collections.emptyList();
        return stockTransferRepository.findBySourceWarehouseIdOrderByIdDesc(warehouse.getId()).stream().map(transfer -> {
            String productName = transfer.getProductId() != null
                ? productRepository.findById(transfer.getProductId()).map(com.erp.inventory.entity.Product::getName).orElse("Unknown")
                : "Unknown";

            String destName = transfer.getDestinationInventoryId() != null
                ? locationRepository.findById(transfer.getDestinationInventoryId()).map(com.erp.inventory.entity.Location::getLocationName).orElse("Unknown Branch")
                : "Unknown Branch";

            return new com.erp.warehouse.dto.StockTransferDTO(
                    transfer.getId(),
                    transfer.getProductId(),
                    productName,
                    transfer.getSourceWarehouse().getId(),
                    transfer.getDestinationInventoryId(),
                    destName,
                    transfer.getQuantityTransferred(),
                    transfer.getStatus(),
                    transfer.getTransferDate()
            );
        }).toList();
    }

    /**
     * Returns IN_TRANSIT stock transfers destined for the given locationId.
     * Used by Regional Warehouses on the Receipts page.
     */
    @Transactional(readOnly = true)
    public java.util.List<com.erp.warehouse.dto.StockTransferDTO> getIncomingTransfers(UUID locationId) {
        if (locationId == null) return Collections.emptyList();

        return stockTransferRepository
                .findByDestinationInventoryIdAndStatus(locationId, "IN_TRANSIT")
                .stream()
                .map(transfer -> {
                    String productName = transfer.getProductId() != null
                        ? productRepository.findById(transfer.getProductId())
                              .map(com.erp.inventory.entity.Product::getName).orElse("Unknown")
                        : "Unknown";

                    String sourceWarehouseName = transfer.getSourceWarehouse() != null
                        ? transfer.getSourceWarehouse().getName()
                        : "المستودع الرئيسي";

                    return new com.erp.warehouse.dto.StockTransferDTO(
                            transfer.getId(),
                            transfer.getProductId(),
                            productName,
                            transfer.getSourceWarehouse() != null ? transfer.getSourceWarehouse().getId() : null,
                            transfer.getDestinationInventoryId(),
                            sourceWarehouseName, // reuse destinationLocationName field as "source" for display
                            transfer.getQuantityTransferred(),
                            transfer.getStatus(),
                            transfer.getTransferDate()
                    );
                }).toList();
    }

    /**
     * Marks an IN_TRANSIT stock transfer as RECEIVED.
     * The batches were already physically moved to the destination during dispatch
     * (via WholeBatchDispatchService.dispatchWholeBatchesFefo), so no additional
     * inventory adjustment is needed — this is purely a status acknowledgement.
     */
    @Transactional
    public void receiveTransferFromWarehouse(Long transferId) {
        com.erp.warehouse.domain.StockTransfer transfer = stockTransferRepository.findById(transferId)
                .orElseThrow(() -> new RuntimeException("Transfer not found: " + transferId));

        if (!"IN_TRANSIT".equals(transfer.getStatus())) {
            throw new RuntimeException("Transfer " + transferId + " is not IN_TRANSIT (current status: " + transfer.getStatus() + ")");
        }

        transfer.setStatus("RECEIVED");
        stockTransferRepository.save(transfer);
        logger.info("Transfer {} marked as RECEIVED by destination location {}",
                transferId, transfer.getDestinationInventoryId());
    }
}
