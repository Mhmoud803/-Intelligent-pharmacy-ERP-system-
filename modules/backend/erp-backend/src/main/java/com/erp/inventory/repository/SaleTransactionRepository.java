package com.erp.inventory.repository;

import com.erp.inventory.entity.SaleTransaction;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.UUID;

public interface SaleTransactionRepository extends JpaRepository<SaleTransaction, Long> {
    List<SaleTransaction> findByLocationId(UUID locationId);
}
