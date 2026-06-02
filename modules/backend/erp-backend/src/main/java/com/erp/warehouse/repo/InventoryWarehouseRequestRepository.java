package com.erp.warehouse.repo;

import com.erp.warehouse.domain.InventoryWarehouseRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface InventoryWarehouseRequestRepository extends JpaRepository<InventoryWarehouseRequest, Long> {
    List<InventoryWarehouseRequest> findAllByOrderByIdDesc();
    List<InventoryWarehouseRequest> findByTargetLocationIdOrderByIdDesc(java.util.UUID targetLocationId);
}
