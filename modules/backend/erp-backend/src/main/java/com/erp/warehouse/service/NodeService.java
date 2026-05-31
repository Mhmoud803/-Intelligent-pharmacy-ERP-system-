package com.erp.warehouse.service;

import com.erp.inventory.entity.Product;
import com.erp.inventory.exception.NotFoundException;
import com.erp.inventory.repository.ProductRepository;
import com.erp.warehouse.domain.*;
import com.erp.warehouse.enums.StockRequestStatus;
import com.erp.warehouse.exception.WarehouseNotFoundException;
import com.erp.warehouse.repo.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@Transactional
public class NodeService {

    private final InventoryNodeRepository nodeRepository;
    private final NodeStockRepository nodeStockRepository;
    private final StockRequestRepository stockRequestRepository;
    private final WarehouseRepository warehouseRepository;
    private final ProductRepository productRepository;
    private final ReorderLevelRepository reorderLevelRepository;
    private final StockOrchestrationService orchestrationService;

    public NodeService(InventoryNodeRepository nodeRepository,
                       NodeStockRepository nodeStockRepository,
                       StockRequestRepository stockRequestRepository,
                       WarehouseRepository warehouseRepository,
                       ProductRepository productRepository,
                       ReorderLevelRepository reorderLevelRepository,
                       StockOrchestrationService orchestrationService) {
        this.nodeRepository = nodeRepository;
        this.nodeStockRepository = nodeStockRepository;
        this.stockRequestRepository = stockRequestRepository;
        this.warehouseRepository = warehouseRepository;
        this.productRepository = productRepository;
        this.reorderLevelRepository = reorderLevelRepository;
        this.orchestrationService = orchestrationService;
    }

    public InventoryNode createNode(String name, Long warehouseId, String location) {
        Warehouse warehouse = warehouseRepository.findById(warehouseId)
                .orElseThrow(() -> new WarehouseNotFoundException("Warehouse not found: " + warehouseId));

        InventoryNode node = new InventoryNode();
        node.setName(name);
        node.setWarehouse(warehouse);
        node.setLocation(location);
        node.setActive(true);
        return nodeRepository.save(node);
    }

    @Transactional(readOnly = true)
    public List<InventoryNode> getAllNodes() {
        return nodeRepository.findAll();
    }

    @Transactional(readOnly = true)
    public InventoryNode getById(Long nodeId) {
        return nodeRepository.findById(nodeId)
                .orElseThrow(() -> new NotFoundException("Node not found: " + nodeId));
    }

    @Transactional(readOnly = true)
    public List<NodeStock> getNodeStock(Long nodeId) {
        if (!nodeRepository.existsById(nodeId)) {
            throw new NotFoundException("Node not found: " + nodeId);
        }
        return nodeStockRepository.findByNodeId(nodeId);
    }

    /**
     * Check if a product is low-stock at a node and trigger orchestration if needed.
     */
    public StockRequest checkAndRequestStock(Long nodeId, UUID productId) {
        InventoryNode node = nodeRepository.findById(nodeId)
                .orElseThrow(() -> new NotFoundException("Node not found: " + nodeId));

        Product product = productRepository.findById(productId)
                .orElseThrow(() -> new NotFoundException("Product not found: " + productId));

        int currentQty = nodeStockRepository.findByNodeIdAndProductId(nodeId, productId)
                .map(NodeStock::getAvailableQuantity)
                .orElse(0);

        int threshold = reorderLevelRepository.findByProductId(productId)
                .map(ReorderLevel::getReorderThreshold)
                .orElse(0);

        if (currentQty >= threshold) {
            return null;
        }

        int deficit = threshold - currentQty;

        StockRequest request = new StockRequest();
        request.setNode(node);
        request.setProduct(product);
        request.setRequestedQuantity(deficit);
        request.setStatus(StockRequestStatus.PENDING);
        StockRequest saved = stockRequestRepository.save(request);

        orchestrationService.handleRequest(saved.getId());

        return stockRequestRepository.findById(saved.getId()).orElse(saved);
    }

    @Transactional(readOnly = true)
    public List<StockRequest> getAllRequests() {
        return stockRequestRepository.findAllByOrderByCreatedAtDesc();
    }

    @Transactional(readOnly = true)
    public List<StockRequest> getRequestsByNode(Long nodeId) {
        return stockRequestRepository.findByNodeId(nodeId);
    }
}
