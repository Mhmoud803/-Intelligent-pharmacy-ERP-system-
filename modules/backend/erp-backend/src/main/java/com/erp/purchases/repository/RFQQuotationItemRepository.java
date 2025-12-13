package com.erp.purchases.repository;

import com.erp.purchases.entity.RFQQuotationItem;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface RFQQuotationItemRepository extends JpaRepository<RFQQuotationItem, Long> {
    List<RFQQuotationItem> findByQuotation_QuotationId(Long quotationId);
}

