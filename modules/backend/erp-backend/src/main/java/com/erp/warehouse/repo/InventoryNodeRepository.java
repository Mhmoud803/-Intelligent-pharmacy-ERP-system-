package com.erp.warehouse.repo;

import com.erp.warehouse.domain.InventoryNode;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryNodeRepository extends JpaRepository<InventoryNode, Long> {

    List<InventoryNode> findByWarehouseId(Long warehouseId);

    List<InventoryNode> findByActiveTrue();

    boolean existsByName(String name);
}
