package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.*;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.repo.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Service
@Transactional
public class StockOrchestrationService {

    private static final Logger log = LoggerFactory.getLogger(StockOrchestrationService.class);

    private final StockRequestRepository stockRequestRepository;
    private final NodeStockRepository nodeStockRepository;
    private final InventoryNodeRepository nodeRepository;
    private final ProductRepository productRepository;
    private final ReorderLevelRepository reorderLevelRepository;
    private final WarehouseInventoryService warehouseInventoryService;
    private final MovementService movementService;
    private final PurchaseRequestService purchaseRequestService;

    public StockOrchestrationService(StockRequestRepository stockRequestRepository,
                                     NodeStockRepository nodeStockRepository,
                                     InventoryNodeRepository nodeRepository,
                                     ProductRepository productRepository,
                                     ReorderLevelRepository reorderLevelRepository,
                                     WarehouseInventoryService warehouseInventoryService,
                                     MovementService movementService,
                                     PurchaseRequestService purchaseRequestService) {
        this.stockRequestRepository = stockRequestRepository;
        this.nodeStockRepository = nodeStockRepository;
        this.nodeRepository = nodeRepository;
        this.productRepository = productRepository;
        this.reorderLevelRepository = reorderLevelRepository;
        this.warehouseInventoryService = warehouseInventoryService;
        this.movementService = movementService;
        this.purchaseRequestService = purchaseRequestService;
    }

    /**
     * Core orchestration: Warehouse → Sibling Node → Purchase escalation.
     */
    public void handleRequest(Long requestId) {
        StockRequest request = stockRequestRepository.findById(requestId)
                .orElseThrow(() -> new NotFoundException("Stock request not found: " + requestId));

        InventoryNode node = request.getNode();
        UUID productId = request.getProduct().getId();
        int needed = request.getRequestedQuantity();
        Long warehouseId = node.getWarehouse().getId();

        // ─── Step 1: Try warehouse stock ────────────────────
        int warehouseAvailable = getWarehouseAvailableSafe(productId, warehouseId);

        if (warehouseAvailable >= needed) {
            log.info("Fulfilling request {} from warehouse {} ({} units)", requestId, warehouseId, needed);

            warehouseInventoryService.decreaseAvailableStock(productId, needed, warehouseId);
            addNodeStock(node.getId(), productId, needed);
            movementService.recordMovement(warehouseId, null, productId, needed);

            request.setStatus(StockRequestStatus.FULFILLED);
            request.setSourceDescription("تم التوريد من المستودع: " + node.getWarehouse().getName());
            request.setResolvedAt(LocalDateTime.now());
            stockRequestRepository.save(request);
            return;
        }

        // ─── Step 2: Try sibling nodes ──────────────────────
        Optional<NodeStock> donor = findDonorNode(productId, warehouseId, node.getId(), needed);

        if (donor.isPresent()) {
            NodeStock donorStock = donor.get();
            log.info("Redirecting request {} from sibling node {} ({} units)",
                    requestId, donorStock.getNode().getId(), needed);

            donorStock.setAvailableQuantity(donorStock.getAvailableQuantity() - needed);
            nodeStockRepository.save(donorStock);
            addNodeStock(node.getId(), productId, needed);

            request.setStatus(StockRequestStatus.REDIRECTED);
            request.setSourceDescription("تم التحويل من فرع: " + donorStock.getNode().getName());
            request.setResolvedAt(LocalDateTime.now());
            stockRequestRepository.save(request);
            return;
        }

        // ─── Step 3: Escalate to purchases ──────────────────
        log.info("Escalating request {} to purchase module ({} units of product {})",
                requestId, needed, productId);

        purchaseRequestService.createPurchaseRequest(productId, needed);

        request.setStatus(StockRequestStatus.ESCALATED);
        request.setSourceDescription("تم رفع طلب شراء — لا يوجد مخزون كافٍ في الشبكة");
        request.setResolvedAt(LocalDateTime.now());
        stockRequestRepository.save(request);
    }

    private int getWarehouseAvailableSafe(UUID productId, Long warehouseId) {
        try {
            return warehouseInventoryService.getAvailableStock(productId, warehouseId);
        } catch (Exception e) {
            return 0;
        }
    }

    /**
     * Find a sibling node under the same warehouse that has surplus stock
     * (available > reorder threshold) sufficient to donate.
     */
    private Optional<NodeStock> findDonorNode(UUID productId, Long warehouseId,
                                               Long excludeNodeId, int needed) {
        int threshold = reorderLevelRepository.findByProductId(productId)
                .map(ReorderLevel::getReorderThreshold)
                .orElse(0);

        List<NodeStock> candidates = nodeStockRepository
                .findByProductIdAndNodeWarehouseId(productId, warehouseId);

        return candidates.stream()
                .filter(ns -> !ns.getNode().getId().equals(excludeNodeId))
                .filter(ns -> ns.getNode().getActive())
                .filter(ns -> (ns.getAvailableQuantity() - threshold) >= needed)
                .max(Comparator.comparingInt(NodeStock::getAvailableQuantity));
    }

    private void addNodeStock(Long nodeId, UUID productId, int quantity) {
        NodeStock stock = nodeStockRepository.findByNodeIdAndProductId(nodeId, productId)
                .orElseGet(() -> {
                    InventoryNode node = nodeRepository.findById(nodeId)
                            .orElseThrow(() -> new NotFoundException("Node not found: " + nodeId));
                    Product product = productRepository.findById(productId)
                            .orElseThrow(() -> new NotFoundException("Product not found: " + productId));
                    NodeStock ns = new NodeStock();
                    ns.setNode(node);
                    ns.setProduct(product);
                    ns.setAvailableQuantity(0);
                    return ns;
                });
        stock.setAvailableQuantity(stock.getAvailableQuantity() + quantity);
        nodeStockRepository.save(stock);
    }
}
