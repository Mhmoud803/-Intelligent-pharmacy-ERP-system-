package com.erp.warehouse.repo;

import com.erp.warehouse.domain.NodeStock;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

import java.util.UUID;

@Repository
public interface NodeStockRepository extends JpaRepository<NodeStock, Long> {

    List<NodeStock> findByNodeId(Long nodeId);

    Optional<NodeStock> findByNodeIdAndProductId(Long nodeId, UUID productId);

    List<NodeStock> findByProductIdAndNodeWarehouseId(UUID productId, Long warehouseId);

    @Query("SELECT COUNT(DISTINCT ns.product.id) FROM NodeStock ns " +
           "JOIN ReorderLevel rl ON rl.product.id = ns.product.id " +
           "WHERE ns.availableQuantity < rl.reorderThreshold")
    long countLowStockProducts();
}
