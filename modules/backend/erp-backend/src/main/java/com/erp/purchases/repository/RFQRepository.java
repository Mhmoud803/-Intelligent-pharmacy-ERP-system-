package com.erp.purchases.repository;

import com.erp.purchases.entity.RFQ;
import com.erp.shared.enums.RFQStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;
import java.util.List;

@Repository
public interface RFQRepository extends JpaRepository<RFQ, Long> {
    
    List<RFQ> findByUserId(Long userId);
    
    List<RFQ> findByStatus(RFQStatus status);
    
    // Note: findBySupplierIdAndStatusIn removed - supplier field doesn't exist in RFQ entity
    
    /**
     * Updates RFQ status using native SQL to handle PostgreSQL custom enum type.
     */
    @Modifying
    @Transactional
    @Query(value = "UPDATE request_for_quotation SET status = CAST(:status AS generic_status_t) WHERE rfq_id = :rfqId", 
           nativeQuery = true)
    void updateStatusById(@Param("rfqId") Long rfqId, @Param("status") String status);
    
    /**
     * Synchronizes the sequence with the current max ID in the table.
     * Uses DO block to avoid returning a result.
     *
     * Edge case: when the table is empty, MAX(rfq_id) is NULL. We must not call
     * setval(seq, 0, true) because PostgreSQL rejects values below MINVALUE (1).
     * Instead we call setval(seq, 1, false) so the next nextval() returns 1.
     */
    @Modifying
    @Transactional
    @Query(value = "DO $$ " +
                   "DECLARE max_id BIGINT; " +
                   "BEGIN " +
                   "  SELECT MAX(rfq_id) INTO max_id FROM request_for_quotation; " +
                   "  IF max_id IS NULL THEN " +
                   "    PERFORM setval('request_for_quotation_rfq_id_seq', 1, false); " +
                   "  ELSE " +
                   "    PERFORM setval('request_for_quotation_rfq_id_seq', max_id, true); " +
                   "  END IF; " +
                   "END $$",
           nativeQuery = true)
    void syncSequence();
    
    /**
     * Inserts a new RFQ using native SQL to handle PostgreSQL custom enum type.
     * Uses nextval to get the sequence value.
     */
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO request_for_quotation (rfq_id, user_id, created_date, status) " +
                   "VALUES (nextval('request_for_quotation_rfq_id_seq'), :userId, :createdDate, CAST(:status AS generic_status_t))", 
           nativeQuery = true)
    void insertRFQ(@Param("userId") Long userId, 
                   @Param("createdDate") LocalDate createdDate, 
                   @Param("status") String status);
    
    /**
     * Gets the last inserted RFQ ID.
     */
    @Query(value = "SELECT currval('request_for_quotation_rfq_id_seq')", nativeQuery = true)
    Long getLastInsertedId();

    /**
     * Inserts an invited supplier mapping.
     */
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO rfq_invited_suppliers (rfq_id, supplier_id) VALUES (:rfqId, :supplierId)", nativeQuery = true)
    void insertInvitedSupplier(@Param("rfqId") Long rfqId, @Param("supplierId") Long supplierId);
}

