package com.erp.purchases.repository;

import com.erp.purchases.entity.RFQQuotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RFQQuotationRepository extends JpaRepository<RFQQuotation, Long> {
    List<RFQQuotation> findByRfq_RfqId(Long rfqId);
}

