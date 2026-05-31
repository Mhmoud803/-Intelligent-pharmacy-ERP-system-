package com.erp.purchases.repository;

import com.erp.purchases.entity.PurchaseOrderItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Modifying;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.UUID;

@Repository
public interface PurchaseOrderItemRepository extends JpaRepository<PurchaseOrderItem, Long> {
    
    /**
     * Find all items for a PO
     */
    List<PurchaseOrderItem> findByPoId(Long poId);
    
    /**
     * Insert a PO item using native SQL
     */
    @Modifying
    @Transactional
    @Query(value = "INSERT INTO \"PO_items\" (po_id, prod_id, unit_price, qty_orderd, discount) " +
                   "VALUES (:poId, :productId, :unitPrice, :quantity, :discount)", 
           nativeQuery = true)
    void insertItem(@Param("poId") Long poId,
                    @Param("productId") UUID productId,
                    @Param("unitPrice") Integer unitPrice,
                    @Param("quantity") Integer quantity,
                    @Param("discount") BigDecimal discount);
    
    /**
     * Delete all items for a PO
     */
    @Modifying
    @Transactional
    @Query(value = "DELETE FROM \"PO_items\" WHERE po_id = :poId", nativeQuery = true)
    void deleteByPoId(@Param("poId") Long poId);
}
