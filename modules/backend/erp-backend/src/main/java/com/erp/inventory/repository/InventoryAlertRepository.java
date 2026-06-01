package com.erp.inventory.repository;

import com.erp.inventory.entity.InventoryAlert;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryAlertRepository extends JpaRepository<InventoryAlert, java.util.UUID> {
    List<InventoryAlert> findByLocationIdAndReadFlagFalseOrderByCreatedAtDesc(java.util.UUID locationId);
    List<InventoryAlert> findByLocationIdAndProductIdOrderByCreatedAtDesc(java.util.UUID locationId, java.util.UUID productId);
    List<InventoryAlert> findByLocationIdOrderByCreatedAtDesc(java.util.UUID locationId, Pageable pageable);
}
