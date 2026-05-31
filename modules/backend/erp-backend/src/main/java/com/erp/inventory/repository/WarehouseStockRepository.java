package com.erp.inventory.repository;

import com.erp.inventory.entity.WarehouseStock;
import jakarta.persistence.LockModeType;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.Optional;
import java.util.UUID;

@Repository
public interface WarehouseStockRepository extends JpaRepository<WarehouseStock, UUID> {

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    Optional<WarehouseStock> findByLocationIdAndBatchId(
            @Param("locationId") UUID locationId, 
            @Param("batchId") UUID batchId
    );
}
