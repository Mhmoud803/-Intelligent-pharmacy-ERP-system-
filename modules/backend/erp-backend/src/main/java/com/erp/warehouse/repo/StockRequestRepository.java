package com.erp.warehouse.repo;

import com.erp.warehouse.domain.StockRequest;
import com.erp.warehouse.enums.StockRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository("warehouseStockRequestRepository")
public interface StockRequestRepository extends JpaRepository<StockRequest, Long> {

    List<StockRequest> findByNodeId(Long nodeId);

    List<StockRequest> findByStatus(StockRequestStatus status);

    List<StockRequest> findAllByOrderByCreatedAtDesc();

    long countByStatus(StockRequestStatus status);
}
