package com.erp.financial.repository;

import com.erp.financial.entity.FinancePayableInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FinancePayableInvoiceRepository extends JpaRepository<FinancePayableInvoice, Long> {
    Optional<FinancePayableInvoice> findByPurchaseOrder_PoId(Long poId);
}
