package com.erp.repository;

import com.erp.entity.WarehouseRequest;
import com.erp.enums.WarehouseRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WarehouseRequestRepository extends JpaRepository<WarehouseRequest, Long> {
    
    List<WarehouseRequest> findByStatus(WarehouseRequestStatus status);
    
    List<WarehouseRequest> findByLocationId(Integer locationId);
}

