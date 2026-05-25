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
    
    List<WarehouseRequest> findByWarehouseId(Long warehouseId);
    
    @Modifying
    @Query(value = "UPDATE warehouse_purchase_order SET status = CAST(:status AS generic_status_t) WHERE id = :id", nativeQuery = true)
    void updateStatusById(@Param("id") Long id, @Param("status") String status);
    
    // Native query to fetch all requests - avoids enum type issues
    @Query(value = "SELECT id, warehouse_id, supplier_id, product_id, " +
                   "CAST(status AS text) as status, requested_qty, requested_date " +
                   "FROM warehouse_purchase_order ORDER BY id DESC", nativeQuery = true)
    List<Object[]> findAllNative();
}

