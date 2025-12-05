package com.erp.purchases.repository;

import com.erp.purchases.entity.WarehouseRequest;
import com.erp.purchases.enums.WarehouseRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface WarehouseRequestRepository extends JpaRepository<WarehouseRequest, Long> {
    
    List<WarehouseRequest> findByStatus(WarehouseRequestStatus status);
    
    List<WarehouseRequest> findByLocationId(Integer locationId);
    
    @Modifying
    @Query(value = "UPDATE replenishment_request SET status = CAST(:status AS generic_status_t) WHERE rep_id = :id", nativeQuery = true)
    void updateStatusById(@Param("id") Long id, @Param("status") String status);
}

