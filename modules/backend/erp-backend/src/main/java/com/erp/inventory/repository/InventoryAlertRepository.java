package com.erp.inventory.repository;

import com.erp.inventory.entity.InventoryAlert;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface InventoryAlertRepository extends JpaRepository<InventoryAlert, java.util.UUID> {
    List<InventoryAlert> findByReadFlagFalseOrderByCreatedAtDesc();
    List<InventoryAlert> findByProductIdOrderByCreatedAtDesc(java.util.UUID productId);
    List<InventoryAlert> findByOrderByCreatedAtDesc(Pageable pageable);
}
