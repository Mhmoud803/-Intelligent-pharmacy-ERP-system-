package com.erp.warehouse.repo;

import com.erp.warehouse.domain.WarehouseTransfer;
import com.erp.warehouse.enums.TransferStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WarehouseTransferRepository extends JpaRepository<WarehouseTransfer, Long> {

    List<WarehouseTransfer> findByStatus(TransferStatus status);

    List<WarehouseTransfer> findBySourceWarehouseId(Long warehouseId);

    List<WarehouseTransfer> findByDestinationWarehouseId(Long warehouseId);

    long countByStatus(TransferStatus status);
}
