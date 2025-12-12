package com.erp.purchases.repository;

import com.erp.purchases.entity.WarehouseRequest;
import com.erp.purchases.enums.WarehouseRequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;

@Repository
public interface WarehouseRequestRepository extends JpaRepository<WarehouseRequest, Long> {

    List<WarehouseRequest> findByStatus(WarehouseRequestStatus status);

    List<WarehouseRequest> findByLocationId(Integer locationId);

    @Modifying
    @Query(value = "UPDATE replenishment_request SET status = CAST(:status AS generic_status_t) WHERE rep_id = :id", nativeQuery = true)
    void updateStatusById(@Param("id") Long id, @Param("status") String status);

    @Modifying
    @Query(value = "INSERT INTO replenishment_request (rep_id, req_loc_id, product_id, supplier_id, requested_qty, requested_date, status) "
            +
            "VALUES (nextval('replenishment_request_rep_id_seq'), :locId, :prodId, :suppId, :qty, :date, CAST(:status AS generic_status_t))", nativeQuery = true)
    void insertRequest(@Param("locId") Integer locId,
            @Param("prodId") Integer prodId,
            @Param("suppId") Integer suppId,
            @Param("qty") Integer qty,
            @Param("date") LocalDate date,
            @Param("status") String status);

    @Query(value = "SELECT currval('replenishment_request_rep_id_seq')", nativeQuery = true)
    Long getLastInsertedId();
}
