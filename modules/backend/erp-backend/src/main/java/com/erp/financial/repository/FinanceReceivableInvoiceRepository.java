package com.erp.financial.repository;

import com.erp.financial.entity.FinanceReceivableInvoice;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface FinanceReceivableInvoiceRepository extends JpaRepository<FinanceReceivableInvoice, Long> {
    Optional<FinanceReceivableInvoice> findBySaleTransaction_Id(Long saleId);
}
