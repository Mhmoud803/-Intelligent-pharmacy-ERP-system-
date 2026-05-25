package com.erp.warehouse.repo;

import com.erp.warehouse.domain.WarehousePurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface WarehousePurchaseOrderRepository extends JpaRepository<WarehousePurchaseOrder, Long> {
}
