package com.erp.purchases.repository;

import com.erp.purchases.entity.RFQItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;
import java.util.UUID;

@Repository
public interface RFQItemRepository extends JpaRepository<RFQItem, Long> {
    
    List<RFQItem> findByRfq_RfqId(Long rfqId);
    
    @Query("SELECT ri FROM RFQItem ri WHERE ri.rfq.rfqId = :rfqId AND ri.productId = :productId")
    Optional<RFQItem> findByRfqIdAndProductId(@Param("rfqId") Long rfqId, 
                                               @Param("productId") UUID productId);
    
    boolean existsByRfq_RfqIdAndProductId(Long rfqId, UUID productId);
}

