package com.erp.purchases.repository;

import com.erp.purchases.entity.PurchaseOrder;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.LocalDate;

@Repository
public interface PurchaseOrderRepository extends JpaRepository<PurchaseOrder, Long> {
    
    /**
     * Inserts a new Purchase Order using native SQL to handle PostgreSQL custom enum type.
     * Returns the generated PO ID.
     */
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO purchase_order (po_id, po_number, order_date, expected_date, supplier_id, requested_by, status, total_amount, rfq_id) " +
                   "VALUES (nextval('purchase_order_po_id_seq'), :poNumber, :orderDate, :expectedDate, :supplierId, :requestedBy, CAST(:status AS generic_status_t), :totalAmount, :rfqId)", 
           nativeQuery = true)
    void insertPO(@Param("poNumber") String poNumber,
                  @Param("orderDate") LocalDate orderDate,
                  @Param("expectedDate") LocalDate expectedDate,
                  @Param("supplierId") Integer supplierId,
                  @Param("requestedBy") Integer requestedBy,
                  @Param("status") String status,
                  @Param("totalAmount") Integer totalAmount,
                  @Param("rfqId") Long rfqId);
    
    /**
     * Gets the last inserted PO ID.
     */
    @Query(value = "SELECT currval('purchase_order_po_id_seq')", nativeQuery = true)
    Long getLastInsertedId();
    
    /**
     * Updates PO status using native SQL to handle PostgreSQL custom enum type.
     */
    @Modifying(clearAutomatically = true, flushAutomatically = true)
    @Transactional
    @Query(value = "UPDATE purchase_order SET status = CAST(:status AS generic_status_t) WHERE po_id = :poId", 
           nativeQuery = true)
    void updateStatusById(@Param("poId") Long poId, @Param("status") String status);
    
    java.util.List<PurchaseOrder> findByStatus(com.erp.purchases.enums.PurchaseOrderStatus status);
}

