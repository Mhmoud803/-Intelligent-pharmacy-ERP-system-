package com.erp.inventory.repository;

import com.erp.inventory.entity.StockRequest;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.UUID;

@Repository("inventoryStockRequestRepository")
public interface StockRequestRepository extends JpaRepository<StockRequest, UUID> {
    List<StockRequest> findByRfqId(Long rfqId);
    List<StockRequest> findByPoId(Long poId);
}
