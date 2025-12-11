package com.erp.repository;

import com.erp.entity.SupplierQuotation;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface SupplierQuotationRepository extends JpaRepository<SupplierQuotation, Long> {
    List<SupplierQuotation> findByRfq_RfqId(Long rfqId);
}




