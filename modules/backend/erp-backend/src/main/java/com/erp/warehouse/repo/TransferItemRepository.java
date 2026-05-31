package com.erp.warehouse.repo;

import com.erp.warehouse.domain.TransferItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TransferItemRepository extends JpaRepository<TransferItem, Long> {

    List<TransferItem> findByWarehouseTransferId(Long warehouseTransferId);

    List<TransferItem> findByProductId(java.util.UUID productId);
}
