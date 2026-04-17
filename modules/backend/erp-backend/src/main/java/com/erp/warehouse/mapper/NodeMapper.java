package com.erp.warehouse.mapper;

import com.erp.warehouse.domain.InventoryNode;
import com.erp.warehouse.domain.NodeStock;
import com.erp.warehouse.domain.StockRequest;
import com.erp.warehouse.dto.NodeResponse;
import com.erp.warehouse.dto.NodeStockResponse;
import com.erp.warehouse.dto.StockRequestResponse;

import java.util.List;

public final class NodeMapper {

    private NodeMapper() {}

    public static NodeResponse toResponse(InventoryNode node) {
        return new NodeResponse(
                node.getId(),
                node.getName(),
                node.getWarehouse().getId(),
                node.getWarehouse().getName(),
                node.getLocation(),
                node.getActive(),
                node.getCreatedAt()
        );
    }

    public static List<NodeResponse> toResponseList(List<InventoryNode> nodes) {
        return nodes.stream().map(NodeMapper::toResponse).toList();
    }

    public static NodeStockResponse toStockResponse(NodeStock stock, int reorderThreshold) {
        String status = stock.getAvailableQuantity() < reorderThreshold ? "LOW" : "NORMAL";
        return new NodeStockResponse(
                stock.getId(),
                stock.getProduct().getId(),
                stock.getProduct().getName(),
                stock.getAvailableQuantity(),
                reorderThreshold,
                status
        );
    }

    public static StockRequestResponse toRequestResponse(StockRequest req) {
        return new StockRequestResponse(
                req.getId(),
                req.getNode().getId(),
                req.getNode().getName(),
                req.getProduct().getId(),
                req.getProduct().getName(),
                req.getRequestedQuantity(),
                req.getStatus().name(),
                req.getSourceDescription(),
                req.getCreatedAt(),
                req.getResolvedAt()
        );
    }

    public static List<StockRequestResponse> toRequestResponseList(List<StockRequest> requests) {
        return requests.stream().map(NodeMapper::toRequestResponse).toList();
    }
}
