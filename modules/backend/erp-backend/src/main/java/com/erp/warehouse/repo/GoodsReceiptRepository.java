package com.erp.warehouse.repo;

import com.erp.warehouse.domain.GoodsReceipt;
import com.erp.warehouse.enums.GoodsReceiptStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface GoodsReceiptRepository extends JpaRepository<GoodsReceipt, Long> {

    List<GoodsReceipt> findByStatus(GoodsReceiptStatus status);

    List<GoodsReceipt> findByWarehouseId(Long warehouseId);

    List<GoodsReceipt> findByPurchaseOrder_PoId(Long poId);

    long countByStatus(GoodsReceiptStatus status);
}
