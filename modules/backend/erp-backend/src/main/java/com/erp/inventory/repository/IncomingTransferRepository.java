package com.erp.inventory.repository;

import com.erp.inventory.entity.IncomingStockTransfer;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository
public interface IncomingTransferRepository extends JpaRepository<IncomingStockTransfer, Long> {
    List<IncomingStockTransfer> findByDestinationLocationIdAndStatus(UUID destinationLocationId, String status);
}
