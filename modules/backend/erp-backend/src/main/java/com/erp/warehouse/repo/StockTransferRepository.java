package com.erp.warehouse.repo;

import com.erp.warehouse.domain.StockTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface StockTransferRepository extends JpaRepository<StockTransfer, Long> {

    List<StockTransfer> findBySourceWarehouseIdOrderByIdDesc(Long warehouseId);

    List<StockTransfer> findByDestinationWarehouseId(Long warehouseId);
    
    List<StockTransfer> findByDestinationInventoryIdAndStatus(UUID destinationInventoryId, String status);
    
    List<StockTransfer> findByStatus(String status);
}
