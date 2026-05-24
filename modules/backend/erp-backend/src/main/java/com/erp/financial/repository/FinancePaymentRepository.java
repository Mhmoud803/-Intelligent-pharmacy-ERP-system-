package com.erp.financial.repository;

import com.erp.financial.entity.FinancePayment;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinancePaymentRepository extends JpaRepository<FinancePayment, Long> {
}
