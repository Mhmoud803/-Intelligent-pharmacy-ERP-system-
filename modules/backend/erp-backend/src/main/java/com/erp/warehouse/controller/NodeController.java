package com.erp.warehouse.controller;

import com.erp.warehouse.domain.InventoryNode;
import com.erp.warehouse.domain.NodeStock;
import com.erp.warehouse.domain.StockRequest;
import com.erp.warehouse.dto.*;
import com.erp.warehouse.mapper.NodeMapper;
import com.erp.warehouse.repo.ReorderLevelRepository;
import com.erp.warehouse.service.NodeService;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.UUID;

@RestController
@RequestMapping("/api/warehouse/nodes")
@CrossOrigin(origins = "*")
public class NodeController {

    private final NodeService nodeService;
    private final ReorderLevelRepository reorderLevelRepository;

    public NodeController(NodeService nodeService,
                          ReorderLevelRepository reorderLevelRepository) {
        this.nodeService = nodeService;
        this.reorderLevelRepository = reorderLevelRepository;
    }

    @PostMapping
    public ResponseEntity<NodeResponse> createNode(@Valid @RequestBody CreateNodeRequest request) {
        InventoryNode node = nodeService.createNode(
                request.name(), request.warehouseId(), request.location());
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(NodeMapper.toResponse(node));
    }

    @GetMapping
    public ResponseEntity<List<NodeResponse>> listNodes() {
        return ResponseEntity.ok(NodeMapper.toResponseList(nodeService.getAllNodes()));
    }

    @GetMapping("/{id}")
    public ResponseEntity<NodeResponse> getNode(@PathVariable Long id) {
        return ResponseEntity.ok(NodeMapper.toResponse(nodeService.getById(id)));
    }

    @GetMapping("/{id}/stock")
    public ResponseEntity<List<NodeStockResponse>> getNodeStock(@PathVariable Long id) {
        List<NodeStock> stocks = nodeService.getNodeStock(id);
        List<NodeStockResponse> response = stocks.stream()
                .map(s -> {
                    int threshold = reorderLevelRepository
                            .findByProductId(s.getProduct().getId())
                            .map(r -> r.getReorderThreshold())
                            .orElse(0);
                    return NodeMapper.toStockResponse(s, threshold);
                })
                .toList();
        return ResponseEntity.ok(response);
    }

    @PostMapping("/{id}/low-stock-checks/{productId}")
    public ResponseEntity<StockRequestResponse> checkLowStock(
            @PathVariable Long id, @PathVariable UUID productId) {
        StockRequest request = nodeService.checkAndRequestStock(id, productId);
        if (request == null) {
            return ResponseEntity.ok().build();
        }
        return ResponseEntity.status(HttpStatus.CREATED)
                .body(NodeMapper.toRequestResponse(request));
    }

    @GetMapping("/requests")
    public ResponseEntity<List<StockRequestResponse>> listRequests() {
        return ResponseEntity.ok(
                NodeMapper.toRequestResponseList(nodeService.getAllRequests()));
    }
}
