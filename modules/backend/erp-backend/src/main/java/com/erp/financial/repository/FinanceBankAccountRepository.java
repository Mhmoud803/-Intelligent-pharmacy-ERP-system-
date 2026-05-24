package com.erp.financial.repository;

import com.erp.financial.entity.FinanceBankAccount;
import org.springframework.data.jpa.repository.JpaRepository;

public interface FinanceBankAccountRepository extends JpaRepository<FinanceBankAccount, Long> {
}
